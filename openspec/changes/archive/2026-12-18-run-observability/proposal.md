# Proposal

## Why

A research run cannot be followed or priced today (issue #12). Spring AI already records a span per model call and per tool call, with model, token (including cache), finish-reason and tool-name attributes, but nothing ties a run together: there is no run span, no per-run token split or cost, a log line only when a run stops early, no custom metrics, and prompts, replies and tool results are not kept anywhere. AG-O1 to AG-O4 and AG-L7 require all of it, and AG-C1 makes the trace agent 1's stored run history. ADR 0002 settled where large payloads go.

## What Changes

- Each run gets a run span (child of the HTTP request span, parent of every model and tool span), carrying the run ID, outcome, steps, tokens by kind, cost in USD, model ID and prompt version.
- The run keeps its token usage split into input, output, cache-read and cache-write tokens per model call, and its cost in USD from the configured price of the model that served each call (the fallback model is priced as itself).
- Every run, whatever its outcome, ends with one log line holding steps, input and output tokens, cache reads, cost, latency, model ID and prompt version (AG-L7).
- Micrometer metrics: runs by outcome, steps, tokens by kind, cost, run latency with p50 and p99, tool calls by result (for the tool error rate), guard trips, fallbacks, and the primary model's circuit-breaker state (AG-O3).
- Prompts, model replies and tool results are written as masked OpenTelemetry log records in the context of their span, and the span carries a reference to its record: the record ID and size (ADR 0002, AG-O2). Span attributes stay free of content and are masked.
- OTLP export of traces, metrics and logs is configured by environment, off when no endpoint is set.

## Capabilities

### New Capabilities

- `run-observability`: the run's trace, its payload log records, its end-of-run log line and the agent's run metrics.

### Modified Capabilities

- `run-cost`: cost is computed and kept per run, across every model call of the run and each call's own model price.

## Impact

- `platform-core`: run usage split by token kind, a run telemetry component (span, log line, metrics), payload recording for Spring AI's chat-model and tool observations, metrics for guard trips and fallbacks.
- `agents/research`: both loop adapters open and close the run telemetry; tool-call results counted; circuit-breaker metrics bound; OTLP and logging configuration; README observability section.
- New dependencies: `resilience4j-micrometer` (circuit-breaker metrics); `opentelemetry-sdk-testing` for tests only.
- Out of scope: Grafana dashboards and alerts, exporting ordinary application logs to Loki (the local stack, #13), sampling policy beyond the default.
