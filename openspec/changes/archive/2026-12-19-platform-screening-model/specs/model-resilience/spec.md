## MODIFIED Requirements

### Requirement: Fallback model on outage
A primary model call that still fails with a transient error after its retries SHALL be sent to the configured fallback model, with the same retries. A refusal, a non-transient error or a call to the screening model SHALL NOT go to the fallback.

#### Scenario: Fallback answers
- **WHEN** the primary model answers 500 to every request and the fallback model answers
- **THEN** the run ends with the fallback's answer

### Requirement: A switched run stays on the fallback
Once a run has sent a call to the fallback model, every later call of that run to its primary model SHALL go to the fallback model. Calls to a screening model SHALL still go to that model.

#### Scenario: Next step after the switch
- **WHEN** a run switched to the fallback at step 2 and calls the model at step 3
- **THEN** the step 3 request goes to the fallback model and the primary receives none
