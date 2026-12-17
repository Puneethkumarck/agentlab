# Tasks

## 1. Usage and cost per run

- [ ] 1.1 Add `ModelReplies.usage(reply)` (input = prompt − cache-read − cache-write) and `ModelReplies.model(reply)` test-first; verify unit tests pass and `RecordingChatModel` uses them
- [ ] 1.2 Extend `RunContext` to sum `TokenUsage` and cost per call through a pricing function, keeping the total-token budget unchanged; verify unit tests cover the two-call cache scenario and the fallback-priced call
- [ ] 1.3 Pass each reply's usage and model from both loops and the run-budget advisor; verify existing run-budget and resilience unit tests still pass

## 2. Run telemetry

- [ ] 2.1 Add `RunTelemetry` in `platform-core` (run observation, summary log line, run metrics) test-first with `TestObservationRegistry` and `SimpleMeterRegistry`; verify attributes, one summary line per outcome, and meter values
- [ ] 2.2 Open and finish the run telemetry in both research adapters with the model ID and prompt versions; verify adapter unit tests pass
- [ ] 2.3 Count tool calls by tool and result, guard trips by guard and stage, and fallbacks; bind circuit-breaker metrics with `resilience4j-micrometer`; verify unit tests for each counter

## 3. Payload records

- [ ] 3.1 Add the payload `ObservationFilter` for chat-model and tool observations test-first: masked record in the span's context, reference ID and size on the observation; verify unit tests including PII masking

## 4. End to end and configuration

- [ ] 4.1 Write `RunObservabilityBusinessTest` with in-memory span and log exporters: one trace per run, GenAI attributes with cache tokens and no content, payload records referenced by ID and size, summary line, metrics, fallback run; verify it passes under `businessTest` and `businessTestHandWrittenLoop`
- [ ] 4.2 Configure OTLP export from environment variables, off when unset; verify an integration test starts with no endpoint and exports nothing
- [ ] 4.3 Add an Observability section to the research README (span names, metric names, payload records, env vars); verify `make fast` passes
