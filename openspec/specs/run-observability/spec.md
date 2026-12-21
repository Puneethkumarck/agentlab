# run-observability Specification

## Purpose

Makes every agent run observable and auditable: one trace per run with its model and tool calls, the run's payloads kept by reference, one summary log line per run, and per-agent run metrics.

## Requirements

### Requirement: One trace per run
Each run SHALL produce one trace in which a run span is an ancestor of every model-call span and tool-call span of that run and of its child runs, under both loops and after a switch to the fallback model.

#### Scenario: Tool call then answer
- **WHEN** a scripted run calls one tool and then answers
- **THEN** its trace holds a run span with two model-call spans and one tool-call span as descendants, all sharing one trace ID

#### Scenario: Every exit path
- **WHEN** a run ends by an answer, a stop rule, an input-guard trip before the first model call, or a model outage that fails the request
- **THEN** its run span is ended with the outcome (or `error` for a failed request), and the run is counted and summarised once

#### Scenario: Every run sampled
- **WHEN** the agent runs with default configuration
- **THEN** every run's trace is recorded (sampling probability 1.0), so the trace stays the run's full history (AG-C1)

#### Scenario: Run span attributes
- **WHEN** a run ends with any outcome
- **THEN** its run span carries the run ID, the outcome, the step count, input, output, cache-read and cache-write tokens, the cost in USD, the model ID and the prompt versions

### Requirement: GenAI attributes on model and tool spans
Every model-call span SHALL carry the model, input, output, cache-read and cache-write tokens and the finish reason, and every tool-call span SHALL carry the tool name; neither SHALL carry prompt, reply or tool content (AG-O1).

#### Scenario: Cached second call
- **WHEN** the second model call of a run is answered with a reply reporting cache-read tokens
- **THEN** its span carries the cache-read token count and the finish reason, and no attribute holds message text

### Requirement: Payloads kept as referenced log records
Each model call's prompt messages and its reply, and each tool call's result as the tool returned it, SHALL be written as an OpenTelemetry log record in the context of its span, with PII masked, and the span SHALL carry the record's ID and size in bytes (ADR 0002, AG-O2). For a tool loop the prompt messages SHALL be the new ones: the whole prompt on the run's first call, then only the messages appended since its previous call. For a workflow run they SHALL be the call's whole prompt, on every call.

#### Scenario: Tool result recorded
- **WHEN** a tool returns a result during a run
- **THEN** a log record holding that result shares the tool span's trace and span IDs, and the tool span's reference attribute names that record's ID and size

#### Scenario: History recorded once
- **WHEN** a tool loop makes two model calls
- **THEN** the second call's record holds only the messages added after the first call, plus its reply

#### Scenario: PII masked in payloads
- **WHEN** a model call's messages hold an e-mail address
- **THEN** the call's log record holds the masked form, not the address

#### Scenario: Workflow calls recorded whole
- **WHEN** a workflow run makes several model calls, in parallel or one after another, some with the same prompt
- **THEN** each call's record holds that call's whole prompt and its own reply

### Requirement: One summary log line per run
Every run, whatever its outcome, SHALL end with one log line holding its run ID, outcome, steps, input and output tokens, cache-read tokens, cost in USD, latency, model ID and prompt versions (AG-L7).

#### Scenario: Answered run
- **WHEN** a run ends answered
- **THEN** exactly one summary line for its run ID is logged with every field filled

#### Scenario: Stopped run
- **WHEN** a run is stopped by a run limit (step cap or token budget)
- **THEN** its summary line names the stop outcome

### Requirement: Run metrics
The agent SHALL publish Micrometer metrics for runs by outcome, steps, tokens by kind, cost in USD, run latency with p50 and p99, tool calls by tool and result, guard trips by guard, stage and verdict, model fallbacks, and the primary model's circuit-breaker state (AG-O3).

#### Scenario: Scripted run
- **WHEN** one scripted run ends answered after one successful tool call
- **THEN** the run counter for outcome ANSWERED, the tool-call counter for that tool with result success, and the cost and latency distributions each record that run

#### Scenario: Tool error
- **WHEN** a tool call returns a tool error (any AGL error code, including a rejected `final_answer`)
- **THEN** the tool-call counter for that tool with result error increases

#### Scenario: Fallback and circuit breaker
- **WHEN** the primary model fails and a run is answered by the fallback model
- **THEN** the fallback counter increases, and the circuit-breaker state metric for the primary model reflects the breaker's state

#### Scenario: Masked span attributes and tags
- **WHEN** a value holding an e-mail address would be recorded as a span attribute or meter tag
- **THEN** it is recorded in masked form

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

### Requirement: Variant and stage in the trace
A run started with a variant SHALL carry it on its run span (`agentlab.run.variant`) and in its summary line (`variant`). A model call made by a stage SHALL carry the stage's name on its chat span (`agentlab.stage`) and, when the model that answered has a price, the call's cost in USD (`agentlab.call.cost_usd`). A run without a variant and a call outside a stage SHALL carry none of these.

#### Scenario: Stage call of a variant
- **WHEN** a run of the variant `baseline` calls the stage `digest`
- **THEN** the run span and the summary name `baseline`, and the chat span names `digest` and the call's cost

#### Scenario: Agent 1
- **WHEN** the research assistant answers a question
- **THEN** its run span, chat spans and summary line are as before

#### Scenario: Model without a price
- **WHEN** a stage is answered by a model that has no price
- **THEN** its chat span names the stage and no cost

### Requirement: An agent can keep text out of the recorded history
An agent SHALL be able to mark a part of a message it sends to the model as withheld. The payload record SHALL then hold a note in place of that part, and the rest of the message as before. An agent that marks nothing SHALL be recorded as before.

#### Scenario: Withheld part
- **WHEN** a model call's message has a part marked as withheld
- **THEN** the call's log record holds the message with a note in place of that part

#### Scenario: Withheld part not found
- **WHEN** a message names a withheld part that its text does not hold
- **THEN** the call's log record holds only the note for that message

### Requirement: Percentiles over any time
The platform SHALL export histogram buckets for runs, screenings, model calls and tool calls, so that percentiles can be computed over any time and over several agents. It SHALL NOT export buckets for steps, tokens and cost.

#### Scenario: Buckets
- **WHEN** a run and its steps are recorded in an agent that sets nothing
- **THEN** the run timer has buckets and the steps summary has none

### Requirement: Objectives are metrics
The platform SHALL report each agent's objectives as gauges from its start: the share of runs that end answered or not found (default 0.95) and the p95 time of a run (default 60 seconds). An agent SHALL be able to set its own.

#### Scenario: Defaults
- **WHEN** an agent starts without objectives of its own
- **THEN** the gauges show 0.95 and 60 seconds

### Requirement: Health checks are not observed
The platform SHALL create no trace and no request metric for a request to the health endpoint, unless the agent sets `agentlab.telemetry.health-checks` to true. Requests to other endpoints SHALL be observed.

#### Scenario: Health check
- **WHEN** the health endpoint or one of its groups is asked
- **THEN** no observation is made

#### Scenario: Another request
- **WHEN** another endpoint is asked, also one whose path only starts with the same letters
- **THEN** it is observed

### Requirement: A made-up tool name is not a label
When the model calls a tool that does not exist, the platform SHALL record the call under the tool name `unknown` in every metric.

#### Scenario: Unknown tool
- **WHEN** the model calls `teleport`, which does not exist
- **THEN** the tool-call counter and the tool timer show an error or a call for `unknown`, and no metric has the label `teleport`

### Requirement: What the cache saves and costs
Each finished run SHALL record two metrics in US dollars, from the prices of the models it called: `agentlab.run.cache.saved`, what its tokens read from the cache cost less than fresh input, and `agentlab.run.cache.extra`, what its tokens written to the cache cost more than fresh input.

#### Scenario: Run with cached tokens
- **WHEN** a run ends that read tokens from the cache and wrote some
- **THEN** both metrics count that run, each with its own tokens

#### Scenario: Run without a cache
- **WHEN** no call of a run reports cached tokens
- **THEN** both metrics count that run with 0

### Requirement: A resumed run is traced as its own
The run span and summary line of a resumed run SHALL name the earlier run, and their steps, tokens and cost SHALL count only what the resumed run did.

#### Scenario: Resumed after two stages
- **WHEN** a chain run resumes one that finished two stages and is answered
- **THEN** its span names the earlier run and counts one step and that call's tokens and cost

### Requirement: A child run has a span and no metrics
A child run SHALL have a span of its own under its parent's run span, with its ID, its parent's ID, the outcome, steps, tokens and cost, and its model calls SHALL be under it. It SHALL NOT count in any run metric and SHALL write no summary line; the parent's numbers SHALL include it.

#### Scenario: Two children
- **WHEN** a run with two child runs is answered
- **THEN** its trace has one run span with two child spans under it, one run is counted, and one summary line holds the tokens and cost of all calls

#### Scenario: Failed child
- **WHEN** a child run fails with a model outage
- **THEN** its span ends with `error`

### Requirement: An agent can add to its run span
An agent SHALL be able to add attributes of its own to the span of a run that has not finished. They SHALL NOT become labels of a metric.

#### Scenario: Editor verdict
- **WHEN** the news desk adds the score of its editor to a run
- **THEN** the run span has the attribute and no meter has a tag for it
