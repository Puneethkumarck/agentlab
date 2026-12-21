## MODIFIED Requirements

### Requirement: Refusal recorded on the run
The run context SHALL accept a refused reply: it adds the reply's tokens, its step being counted when it was reserved, and sets the stop outcome to `MODEL_REFUSED` unless a stop is already set, auditing it like any other stop. A reply is refused when its finish reason is `refusal`, case ignored. The budget advisor SHALL stop the run on a refused reply, unless the call is a vote: then it adds the tokens, applies the after-reply stop rules and lets the run go on.

#### Scenario: Refused reply
- **WHEN** the model replies with finish reason `refusal` during a run
- **THEN** the run's stop outcome is `MODEL_REFUSED`, one stop event is audited, and the next before-call check stops the run

#### Scenario: Already stopped
- **WHEN** a guard has tripped and the model then replies with a refusal
- **THEN** the stop outcome stays `GUARD_TRIPPED`

#### Scenario: Refused vote
- **WHEN** a vote is refused
- **THEN** its step and tokens count, no stop is set, and the run's next call is made
