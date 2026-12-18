# Spec Delta

## ADDED Requirements

### Requirement: Observability comes with the platform
An agent SHALL get run telemetry, payload records, the metered audit log, masking of observations and meter tags, tool-call metering, every-run sampling and the OTLP export settings by depending on the platform, with no wiring or settings of its own beyond its application name and its model prices. The agent's name in metrics and logs SHALL be its application name.

#### Scenario: A minimal agent
- **WHEN** an application that depends on the platform, sets its application name and defines its model prices starts
- **THEN** it samples every run, tags every meter with `agent` set to that name, captures no prompt, completion or tool content, and exports nothing over OTLP

#### Scenario: No application name
- **WHEN** an application that depends on the platform starts without an application name
- **THEN** startup fails with a message naming `spring.application.name`

#### Scenario: Agent overrides a bean
- **WHEN** an agent defines its own bean of a type the platform provides
- **THEN** the platform's bean is not created and the agent's is used

#### Scenario: Agent overrides a setting
- **WHEN** an agent's own configuration sets one of the platform's observability settings
- **THEN** the agent's value is used

#### Scenario: Tool-call metering stays outermost
- **WHEN** an agent adds its own tool-calling decorator and a tool result is rejected by it
- **THEN** the tool-call counter records the result as the model received it, an error

## MODIFIED Requirements

### Requirement: Telemetry export by configuration
Traces, metrics and payload log records SHALL be exported over OTLP only when export is switched on by environment (`AGENTLAB_OTLP_ENABLED`), to the OTLP endpoint set by environment (`OTEL_EXPORTER_OTLP_ENDPOINT`, default `http://localhost:4318`, the local stack's collector).

#### Scenario: Export off
- **WHEN** the agent starts without export switched on
- **THEN** it creates no OTLP exporter and no OTLP meter registry

#### Scenario: Export on
- **WHEN** the agent starts with export switched on and an endpoint set
- **THEN** traces, payload records and metrics are exported to that endpoint's `/v1/traces`, `/v1/logs` and `/v1/metrics`

#### Scenario: Same for every agent
- **WHEN** any application that depends on the platform starts, with or without export switched on
- **THEN** its exporters follow the two scenarios above with no export settings of its own
