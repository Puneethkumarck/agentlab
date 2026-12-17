## ADDED Requirements

### Requirement: Bounded runs
Every research run SHALL be bounded by a run budget read from `research.run.max-steps`, `research.run.token-budget` and `research.run.timeout`, defaulting to 10, 60000 and 120s. A run stopped by a limit SHALL return 200 with its outcome, its error code (`STEP_LIMIT` `AGL-RES-0006`, `BUDGET_EXHAUSTED` `AGL-RES-0007`, `TIMEOUT` `AGL-RES-0008`, `STAGNATED` `AGL-RES-0009`), the run ID, and no report and no missing part (AG-L2, AG-X4).

#### Scenario: Step limit
- **WHEN** the step cap is 3 and the model asks for a different tool call on each of its first three replies
- **THEN** the response is 200 with outcome `STEP_LIMIT`, code `AGL-RES-0006`, a run ID and no report, after exactly 3 model requests

#### Scenario: Budget exhausted
- **WHEN** the model's first reply reports more tokens than the token budget
- **THEN** the response is 200 with outcome `BUDGET_EXHAUSTED`, code `AGL-RES-0007`, a run ID and no report, after 1 model request, and the tool it asked for is not called

#### Scenario: Timeout
- **WHEN** the timeout is 1 s and the model's first reply takes longer than that
- **THEN** the response is 200 with outcome `TIMEOUT`, code `AGL-RES-0008`, a run ID and no report, after 1 model request

#### Scenario: Stagnated
- **WHEN** the model asks for the same `wiki_search` call on two replies in a row
- **THEN** the response is 200 with outcome `STAGNATED`, code `AGL-RES-0009`, a run ID and no report, after 2 model requests, and Wikipedia is searched once

#### Scenario: No repair after a stop
- **WHEN** a run is stopped by a limit
- **THEN** no final-answer reminder is sent to the model
