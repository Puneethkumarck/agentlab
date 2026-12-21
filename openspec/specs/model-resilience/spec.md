# model-resilience Specification

## Purpose

Keeps a run answering through a model outage: bounded retries on transient errors, a circuit breaker on the primary model, and a fallback model that takes over, without confusing an outage with a refusal.

## Requirements

### Requirement: Transient errors retried, others not
Every model call of a run SHALL be retried at most 3 times, with exponential backoff, when it fails with a 429, a 5xx, or a timeout or connection failure on the client side. Any other error SHALL NOT be retried, and no provider client SHALL retry on its own, so the attempts never stack.

#### Scenario: Primary keeps failing
- **WHEN** the primary model answers 500 to every request
- **THEN** it receives exactly 4 requests (one call and 3 retries) before the fallback is tried

#### Scenario: Primary recovers
- **WHEN** the primary model answers 529 once and then a reply
- **THEN** the run uses that reply, after 2 requests to the primary and none to the fallback

#### Scenario: Client error
- **WHEN** the primary model answers 400
- **THEN** it receives exactly 1 request and the fallback none

### Requirement: Fallback model on outage
A primary model call that still fails with a transient error after its retries SHALL be sent to the configured fallback model, with the same retries. A refusal, a non-transient error or a call to the screening model SHALL NOT go to the fallback.

#### Scenario: Fallback answers
- **WHEN** the primary model answers 500 to every request and the fallback model answers
- **THEN** the run ends with the fallback's answer

### Requirement: Circuit breaker on the primary
The primary model SHALL sit behind a circuit breaker that counts one failure per call whose retries end in a transient error, and nothing else. While the breaker is open, calls SHALL go straight to the fallback model without a request to the primary.

#### Scenario: Open breaker
- **WHEN** enough primary calls have failed to open the breaker and a new call comes
- **THEN** the call goes to the fallback model and the primary receives no request

#### Scenario: Refusals and client errors do not open it
- **WHEN** primary calls return refusals or 400s
- **THEN** the breaker stays closed

### Requirement: A switched run stays on the fallback
Once a run has sent a call to the fallback model, every later call of that run to its primary model SHALL go to the fallback model. A parent run and its child runs SHALL switch together. Calls to a screening model SHALL still go to that model.

#### Scenario: Next step after the switch
- **WHEN** a run switched to the fallback at step 2 and calls the model at step 3
- **THEN** the step 3 request goes to the fallback model and the primary receives none

#### Scenario: Switch in a child run
- **WHEN** one child run moved to the fallback model
- **THEN** the later calls of its parent and of the other children go to the fallback model

### Requirement: Thinking dropped on the switch
A call sent to the fallback model SHALL carry no thinking block that the fallback model did not write in that run, whichever of the run's calls the reply belongs to. Thinking blocks of the fallback model's own replies SHALL be sent back to it unchanged. Text, tool calls and tool results SHALL stay as they were.

#### Scenario: Thinking before the switch
- **WHEN** the primary replied with a thinking block and a tool call at step 1 and failed at step 2
- **THEN** the fallback request holds the tool call and its result and no thinking block

#### Scenario: Fallback keeps its own thinking
- **WHEN** a switched run's fallback model replied with a thinking block and a tool call, and the run makes its next call
- **THEN** that call holds the fallback's thinking block and no thinking block from before the switch

#### Scenario: Repair of a call beside the one that switched
- **WHEN** one of two calls in flight gets an invalid reply with a thinking block from the primary, and the other call then moves the run to the fallback model
- **THEN** the repair of the first goes to the fallback model without that thinking block

### Requirement: Outage past the fallback
When the fallback model also fails with a transient error after its retries, the model call SHALL fail with a model-unavailable error that names the run.

#### Scenario: Both models down
- **WHEN** the primary and the fallback model both answer 503 to every request
- **THEN** the call fails with a model-unavailable error carrying the run ID, after 4 requests to each model
