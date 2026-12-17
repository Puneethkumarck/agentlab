# Spec Delta

## ADDED Requirements

### Requirement: Stops are audited
The run context SHALL write one audit event when its stop outcome is first set, by a stop rule or a guard trip, carrying the run ID, the outcome, and the steps, tokens and elapsed time used. Later checks that return the same stop SHALL NOT write it again, whichever loop runs.

#### Scenario: Stop audited once
- **WHEN** a run stops with `BUDGET_EXHAUSTED` and the loop checks the stop twice more
- **THEN** exactly one run-stopped event with the run ID and `BUDGET_EXHAUSTED` is audited

### Requirement: Guard trip recorded on the run
The run context SHALL accept a guard trip, which sets its stop outcome to `GUARD_TRIPPED` unless a stop is already set, so every later before-call check stops the run.

#### Scenario: Trip then next call
- **WHEN** a guard trips and the loop asks whether it may call the model
- **THEN** the answer is a stop with `GUARD_TRIPPED`
