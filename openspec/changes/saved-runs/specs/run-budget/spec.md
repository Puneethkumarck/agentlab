## ADDED Requirements

### Requirement: A tool loop can go on with what it had used
A tool-loop run SHALL be able to start with the steps, tokens, last step and choice of model of an earlier part of the same run. Its limits SHALL count from there; its time SHALL start again.

#### Scenario: Steps carried over
- **WHEN** a loop with a limit of 3 steps starts with 2 used
- **THEN** it makes one more model call and then stops with `STEP_LIMIT`

#### Scenario: Same lookups as before the stop
- **WHEN** the first reply after going on asks for the lookups of the last step before
- **THEN** the run stops with `STAGNATED`
