## 1. Reserve a step

- [x] 1.1 `RunContext.reserveStep()` with unit tests: a second reservation before the first reply counts, parallel reservations stop at the cap, a step whose call fails stays counted, a refused reservation counts nothing
- [x] 1.2 `RunBudgetAdvisor` and research's hand-written loop use it; an advisor test with more parallel calls than steps left, and one with a failing call

## 2. Workflow runs

- [x] 2.1 `RunContext.startWorkflow` and an optional goal tool; `StopRules` and `GuardAdvisor` follow; unit tests
- [x] 2.2 A workflow run's calls each record their whole prompt and reply; `PayloadRecorder` tests for a repair and for parallel calls; stage tests use a workflow run

## 3. Record it

- [x] 3.1 Step, Workflow and Run history in `platform-core/CONTEXT.md`; run the fast gate
