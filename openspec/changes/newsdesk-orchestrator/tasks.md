## 1. Platform

- [ ] 1.1 `ChildRuns` and the parent's side in `RunContext`; tests for the equal share, shares held at the same time, unused tokens returned, the parent's caps and clock, usage, calls, the fallback switch and checkpoints at the parent
- [ ] 1.2 `StageCaller.saved`; a test that it makes no call and refuses a saved text that breaks the rules
- [ ] 1.3 `RunTelemetry`'s child span; a test that no run metric or summary line counts it

## 2. Domain

- [ ] 2.1 `Variant.ORCHESTRATOR_WORKERS`; the plan's check in `Grouping`; a unit test for every rule

## 3. Engine

- [ ] 3.1 The `plan` and worker prompts, limits in `application.yml`, prompt versions
- [ ] 3.2 `OrchestratorWorkflow`; unit tests for each way a run ends, the shares, the cap on calls in flight, what is not asked after a failure, and a resume after a switch to the fallback model

## 4. Scripted business tests

- [ ] 4.1 Mixed stories, exact count, nothing in scope, an invalid worker, fencing and request shape, trace
- [ ] 4.2 Resume after an outage and after a timeout; checkpoints gone after any other ending

## 5. Documentation

- [ ] 5.1 README with its picture chapter, ERRORS, CONTEXT, THREAT-MODEL, the root README, the platform glossary and the figures

## 6. Eval and recording

- [ ] 6.1 The variant's scenarios and expected calls, with unit tests; the replay tests
- [ ] 6.2 Paid fixture-day eval (cap $3); its row and its README lines
- [ ] 6.3 The recording by the owner, or with the owner's approval; business tests replay it; what it showed, in the README
