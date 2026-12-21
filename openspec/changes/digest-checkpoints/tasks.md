## 1. Platform: port and Postgres

- [x] 1.1 `CheckpointKey`, `CheckpointStore`, `Checkpoints` (the hold a run works with) and `KeyHeldException`; unit tests
- [x] 1.2 SQL and the migration in a schema of its own, the jOOQ adapter with an injected clock; integration tests for every claim, holder and fallback scenario, and for claims made at once
- [x] 1.3 Auto-configuration behind a `DataSource` and `agentlab.checkpoints.enabled`; tests that research starts without a database and that the team Slack agent's own migrations still run

## 2. Platform: runs and stages

- [x] 2.1 `RunContext` starts with an earlier run's steps and tokens; unit tests for the cap, the budget and the time
- [x] 2.2 `StageCaller` reads and saves checkpoints, also for a valid reply that crossed the timeout; unit tests
- [x] 2.3 Telemetry of a resumed run

## 3. News desk

- [x] 3.1 The request key; unit tests that each part of it changes it
- [x] 3.2 `DigestEngine` takes `fresh`; `WorkflowDigestAdapter` claims, resumes, and releases or deletes by how the run ended; unit tests per ending
- [x] 3.3 `fresh`, `resumedFrom` and `AGL-NWS-0204` in the API; integration tests
- [x] 3.4 Business tests: resume after a timeout, an outage and a crash, fresh, held key, answered; tables emptied before each test
- [x] 3.5 The eval and the recorder send `fresh` and run on a Postgres of their own that they stop

## 4. Stack and documentation

- [x] 4.1 `compose.yaml` and its test; `DATABASE_*` kept out of the news desk's tests
- [x] 4.2 README, ERRORS, CONTEXT, THREAT-MODEL, `harness.md`'s eval and recording lines
