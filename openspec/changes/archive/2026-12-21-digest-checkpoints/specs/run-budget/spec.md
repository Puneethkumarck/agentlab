## ADDED Requirements

### Requirement: A resumed run carries over steps and tokens
A resumed run SHALL start with the earlier run's steps and tokens counted against its step cap and token budget, and with its whole timeout ahead of it. Only calls that got a reply SHALL be carried over as steps.

#### Scenario: Step cap across runs
- **WHEN** a run with a cap of 6 resumes one that used 5 steps
- **THEN** it may make one model call, and the next ends it `STEP_LIMIT`

#### Scenario: Time
- **WHEN** a run resumes one that timed out
- **THEN** its elapsed time starts at zero
