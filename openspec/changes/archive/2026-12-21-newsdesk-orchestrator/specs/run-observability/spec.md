## ADDED Requirements

### Requirement: A child run has a span and no metrics
A child run SHALL have a span of its own under its parent's run span, with its ID, its parent's ID, the outcome, steps, tokens and cost, and its model calls SHALL be under it. It SHALL NOT count in any run metric and SHALL write no summary line; the parent's numbers SHALL include it.

#### Scenario: Two children
- **WHEN** a run with two child runs is answered
- **THEN** its trace has one run span with two child spans under it, one run is counted, and one summary line holds the tokens and cost of all calls

#### Scenario: Failed child
- **WHEN** a child run fails with a model outage
- **THEN** its span ends with `error`

## MODIFIED Requirements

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
