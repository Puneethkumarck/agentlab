# Spec Delta

## Purpose

Makes every agent run observable and auditable: one trace per run with its model and tool calls, the run's payloads kept by reference, one summary log line per run, and per-agent run metrics.

## ADDED Requirements

### Requirement: One trace per run
Each run SHALL produce one trace in which a run span is the parent of every model-call span and tool-call span of that run, under both loops and after a switch to the fallback model.

#### Scenario: Tool call then answer
- **WHEN** a scripted run calls one tool and then answers
- **THEN** its trace holds a run span with two model-call spans and one tool-call span as descendants, all sharing one trace ID

#### Scenario: Run span attributes
- **WHEN** a run ends with any outcome
- **THEN** its run span carries the run ID, the outcome, the step count, input, output, cache-read and cache-write tokens, the cost in USD, the model ID and the prompt versions

### Requirement: GenAI attributes on model and tool spans
Every model-call span SHALL carry the model, input, output, cache-read and cache-write tokens and the finish reason, and every tool-call span SHALL carry the tool name; neither SHALL carry prompt, reply or tool content (AG-O1).

#### Scenario: Cached second call
- **WHEN** the second model call of a run is answered with a reply reporting cache-read tokens
- **THEN** its span carries the cache-read token count and the finish reason, and no attribute holds message text

### Requirement: Payloads kept as referenced log records
Each model call's prompt and reply, and each tool call's result, SHALL be written as an OpenTelemetry log record in the context of its span, with PII masked, and the span SHALL carry the record's ID and size in bytes (ADR 0002, AG-O2).

#### Scenario: Tool result recorded
- **WHEN** a tool returns a result during a run
- **THEN** a log record holding that result shares the tool span's trace and span IDs, and the tool span's reference attribute names that record's ID and size

#### Scenario: PII masked in payloads
- **WHEN** a question holds an e-mail address
- **THEN** the prompt's log record holds the masked form, not the address

### Requirement: One summary log line per run
Every run, whatever its outcome, SHALL end with one log line holding its run ID, outcome, steps, input and output tokens, cache-read tokens, cost in USD, latency, model ID and prompt versions (AG-L7).

#### Scenario: Answered run
- **WHEN** a run ends answered
- **THEN** exactly one summary line for its run ID is logged with every field filled

#### Scenario: Stopped run
- **WHEN** a run is stopped by its token budget
- **THEN** its summary line names the stop outcome

### Requirement: Run metrics
The agent SHALL publish Micrometer metrics for runs by outcome, steps, tokens by kind, cost in USD, run latency with p50 and p99, tool calls by tool and result, guard trips by guard and stage, model fallbacks, and the primary model's circuit-breaker state (AG-O3).

#### Scenario: Scripted run
- **WHEN** one scripted run ends answered after one successful tool call
- **THEN** the run counter for outcome ANSWERED, the tool-call counter for that tool with result success, and the cost and latency distributions each record that run

#### Scenario: Tool error
- **WHEN** a tool call ends with a tool error
- **THEN** the tool-call counter for that tool with result error increases

### Requirement: Telemetry export by configuration
Traces, metrics and payload log records SHALL be exported over OTLP to endpoints set by environment, and SHALL not be exported when no endpoint is set.

#### Scenario: No endpoint
- **WHEN** the agent starts with no OTLP endpoint configured
- **THEN** it starts and serves runs without trying to export
