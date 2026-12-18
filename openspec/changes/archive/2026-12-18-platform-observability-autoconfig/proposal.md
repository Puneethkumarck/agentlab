# Proposal

## Why

The observability classes live in `platform-core`, but the code that wires them up and the settings they need live in `agents/research` (#45). Every new agent would copy them, and an agent that missed one would lose every sampled run (Boot samples 0.1 by default, AG-C1) or its `agent` meter tag (AG-O3). AG-H4 puts cross-cutting behaviour in `platform-core`, never copied into an agent. With one agent today, the move costs least now.

## What Changes

- `platform-core` gets its first auto-configuration. It builds the run telemetry, the payload recorder, the metered audit log, the masking observation and meter filters, and the tool-calling decorator chain (metering outermost, then fencing, then the agent's own decorators). Each bean backs off when an agent defines its own.
- The agent's name comes from `spring.application.name`. The `AGENT` constant in research goes away.
- `platform-core` ships the shared observability settings as low-precedence defaults: sampling 1.0, the OTLP export switches and endpoints, the `agent` meter tag, and content capture off. An agent picks them up just by depending on `platform-core`, and can still override them in its own `application.yml`.
- Research keeps only what is its own: its name, model prices, its repair decorator, `logback-spring.xml`, and the guard list.
- The telemetry export tests move to `platform-core`. Research keeps a test that its resolved configuration still holds the platform's settings.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `run-observability`: export and sampling become platform behaviour for every agent; adds a requirement that an agent gets observability by depending on the platform.
- `guardrails`: "Content capture off" is pinned for every agent's resolved configuration, not just research's `application.yml`.

## Impact

- `platform-core`: new `telemetry` auto-configuration, an `EnvironmentPostProcessor`, `META-INF` registration files, a defaults YAML, and an integration test suite with a small test application (test-scoped actuator, OpenTelemetry starter and OTLP exporters).
- `agents/research`: `TelemetryConfiguration` deleted; `GuardrailsConfiguration`, `ToolCallingConfiguration` and `application.yml` shrink; two integration tests move out.
- No change to any API, metric name, span or log record.
