# Tasks

## 0. Probe the libraries

- [x] 0.1 Write a first `RunObservabilityBusinessTest` case with in-memory span and log-record exporters (flushed and reset per test) and no production change; record in design.md what it shows: default sampling, export defaults with no endpoint, whether a `LoggerProvider` exists, and whether model and tool spans share the request's trace under both loops

## 1. Usage and cost per run

- [x] 1.1 Add `ModelReplies.usage(reply)` (input = prompt − cache-read − cache-write) and a model resolver (reply's model, else the request's) test-first, after reading why `RecordingChatModel.model` takes the prompt; verify unit tests pass and `RecordingChatModel` uses them
- [x] 1.2 Extend `RunContext` to keep each `ModelCall` (served model and `TokenUsage`) and sum usage, and `ModelPrices.cost(calls)` to price each call at its own model (unpriced = 0), keeping the total-token budget unchanged; verify unit tests cover the two-call cache scenario and the unpriced model
- [x] 1.3 Record each call in `ModelFallbackAdvisor`, which both loops pass through and which alone knows whether the primary or the fallback model served it; verify the fallback advisor test records primary then fallback

## 2. Run telemetry

- [x] 2.1 Add `RunTelemetry` in `platform-core` (run observation, summary log line, run metrics) test-first with `TestObservationRegistry` and `SimpleMeterRegistry`; verify attributes, one summary line per outcome, and meter values
- [x] 2.2 Open the run telemetry before the input guard and finish it in a `finally` in both research adapters, with the model ID and prompt versions; verify adapter unit tests cover answered, guard-tripped and model-failure exits
- [x] 2.3 Count tool calls by tool and result where `ToolError` results are produced, guard trips by guard and stage, and fallbacks; bind circuit-breaker metrics with `resilience4j-micrometer`; verify unit tests for each counter

## 3. Payload records

- [x] 3.1 Add the payload `ObservationFilter` for chat-model and tool observations test-first: masked record in the span's context, reference ID and size on the observation; verify unit tests including PII masking

## 4. End to end and configuration

- [x] 4.1 Write `RunObservabilityBusinessTest` with in-memory span and log exporters: one trace per run, GenAI attributes with cache tokens and no content, payload records referenced by ID and size, summary line, metrics, fallback run; verify it passes under `businessTest` and `businessTestHandWrittenLoop`
- [x] 4.2 Configure OTLP export from environment variables with explicit enabled flags, off when unset, and sampling probability 1.0; verify an integration test starts with no endpoint and exports nothing
- [x] 4.3 Add an Observability section to the research README (span names, metric names, payload records, env vars); verify `make fast` passes
