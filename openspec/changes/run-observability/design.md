# Design

## Context

See proposal.md for why. Spring AI 2.1 records a `gen_ai.client.operation` observation per model call (model, input/output/cache-read/cache-write tokens, finish reasons) and a `spring.ai.tool` observation per tool call (tool name); prompt and tool content capture is off by configuration, and `MaskingObservationFilter` / `MaskingMeterFilter` mask every key value and tag. Boot's OpenTelemetry starter bridges Micrometer observations to OTel spans and provides an `OpenTelemetry` bean with tracer, meter and logger providers; OTLP log export is enabled by `management.opentelemetry.logging.export.otlp.endpoint`. `RunContext` (platform-core, Spring-free) counts steps and total tokens only; `ModelPrices` exists but nothing in main code prices a run. Both loop adapters build a `ResearchRunContext` and end with `run.outcome(validator)`.

## Goals / Non-Goals

**Goals:** one run span per run around both loops; usage by kind and cost per run; one summary log line per run; the AG-O3 metric set; payload log records referenced from their span (ADR 0002); OTLP export by environment.

**Non-Goals:** dashboards and alerts; shipping ordinary application logs to Loki (#13 decides); changing the run budget, which keeps counting total tokens; a domain-level port for telemetry (it is infrastructure, like the model adapter).

## Decisions

- **Run span as a Micrometer `Observation`** named `agentlab.run`, opened in `platform-core` by a `RunTelemetry` component and kept open in scope for the whole run in both adapters, so Spring AI's model and tool observations become its children with no change to their code. Low-cardinality: agent and outcome; high-cardinality: run ID, tokens by kind, cost, model ID, prompt versions. An Observation rather than a raw OTel span keeps one API for spans and metrics and lets the existing masking filter apply.
- **Usage per run in `RunContext`, recorded by `ModelFallbackAdvisor`.** The run-budget advisor sits outside the fallback advisor in the framework loop and sees the primary model even when the fallback answered, and reply metadata may name a dated model variant, so the fallback advisor, which sends the actual request, records a `ModelCall(model, usage)` on the run. Usage is the call's `TokenUsage` (split as `RecordingChatModel` does today: Spring AI's prompt tokens include both cache counts) and the model ID that served it; `RunContext` sums usage and cost through a Spring-free pricing function backed by `ModelPrices`. The token budget is unchanged. `ModelReplies` gains `usage(reply)` and `model(reply)`, and `RecordingChatModel` reuses them.
- **Summary log line** on logger `agentlab.run`, one JSON object per run, written by `RunTelemetry.finish` for every outcome, so ANSWERED, NOT_FOUND and INVALID_ANSWER runs are no longer silent.
- **Metrics** (all tagged `agent=research`): `agentlab.runs{outcome}` counter; `agentlab.run.steps` and `agentlab.run.cost.usd` summaries; `agentlab.run.tokens{kind}` summary; `agentlab.run.duration` timer publishing p50 and p99; `agentlab.tool.calls{tool,result}` counter (result `success` or `error`, error meaning a tool result with an AGL error code); `agentlab.guard.trips{guard,stage}` counter from `Guardrails`; `agentlab.model.fallbacks` counter from `ModelFallbackAdvisor`; circuit-breaker state through `resilience4j-micrometer`'s tagged metrics on the existing `model-primary` breaker. Standard binding beats a hand-written gauge.
- **Payload records via an `ObservationFilter`** on `ChatModelObservationContext` and `ToolCallingObservationContext`. Filters run when an observation stops, before the tracing handler ends the span, so the filter can read the span context, emit the record through the OTel Logs API (`OpenTelemetry.getLogsBridge()`) under that span's context, and add the reference key values (`agentlab.payload.ref`, `agentlab.payload.bytes`) to the observation. Each message is recorded once: the first call records the whole prompt, later calls only the messages appended since (the history is append-only, AG-M10), tracked through the `RunContext` in the prompt's tool context. Every payload is referenced, not only large ones: content is never inline on a span, so a size threshold would add a rule without changing where content lives. Content is masked by `PiiMasker` before it is written.
- **Tests** at two levels: unit tests of `RunContext`, `RunTelemetry` (with `TestObservationRegistry`, `SimpleMeterRegistry`) and the payload filter; one business test class under both loops that runs scripted conversations with in-memory span and log-record exporters (`opentelemetry-sdk-testing`) registered as beans, asserting the trace tree, attributes, payload references and metrics.
- **Every exit path in a `finally`:** the adapters open the telemetry before the input guard and finish it in a `finally`, so guard trips, early returns and thrown model failures (outcome tag `error`) are spanned, counted and summarised once.
- **Sampling 1.0** by default (`management.tracing.sampling.probability`), since the trace is the run's history (AG-C1).
- **Export config:** `management.opentelemetry.tracing.export.otlp.endpoint`, `...logging.export.otlp.endpoint` and `management.otlp.metrics.export.url` read from environment variables with no default; export is disabled when unset, so tests and local runs without the stack do not try to connect.

## Risks / Trade-offs

- [The filter-time span lookup depends on Micrometer Tracing's `TracingContext` being in the observation context] → the business test asserts trace and span IDs on the payload record; if the lookup fails the test fails.
- [Payload records double the data per run] → acceptable for an agent with no production traffic; sampling and retention are Loki's (ADR 0002).
- [Boot 4.2's exact OTLP property names] → checked against Boot docs while applying; the export-off scenario test guards the default.

## Probe results (task 0.1)

A scripted tool-then-answer run under both loops, with in-memory span and log-record exporters registered as beans:

- **Sampling:** no `management.tracing.sampling.probability` is set, and Boot's default (0.1) exported no span at all from the probe run. With 1.0 every span is exported, so 1.0 is a required default, not a preference.
- **Export defaults:** with no endpoint configured, an `OtlpMeterRegistry` still publishes every minute to `http://localhost:4318/v1/metrics`. Metrics export needs an explicit `enabled` flag tied to an endpoint.
- **Logs:** an `SdkLoggerProvider` bean exists with no endpoint set, so payload records can be emitted through the OTel Logs API and caught by an in-memory exporter.
- **Trace tree:** under both loops every span shares the request's trace ID. The root is `http post /v1/questions`; the framework loop nests `spring_ai chat_client` → `tool_calling` → advisor spans → `chat claude-opus-5-5` and `execute_tool <name>`; the hand-written loop has one `spring_ai chat_client` per step, and its `execute_tool` spans sit directly under the HTTP span. The run span therefore goes between the HTTP span and these, opened in scope by each adapter.
