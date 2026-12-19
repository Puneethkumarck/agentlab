## MODIFIED Requirements

### Requirement: Fallback model on outage
A primary model call that still fails with a transient error after its retries SHALL be sent to the configured fallback model, with the same retries. A refusal, a non-transient error or a call to the screening model SHALL NOT go to the fallback.

#### Scenario: Fallback answers
- **WHEN** the primary model answers 500 to every request and the fallback model answers
- **THEN** the run ends with the fallback's answer
