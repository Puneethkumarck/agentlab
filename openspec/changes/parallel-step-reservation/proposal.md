## Why

Agent 2's workflows make several model calls at once (its parallel votes and its workers). Two platform behaviours assume one call at a time (#90). The step cap is checked before a call but the step is counted after it, so parallel calls all pass the check and overshoot the cap. The run history records only the messages added since the run's previous call, which fits one growing conversation and not the separate prompts of stages and votes.

## What Changes

- **BREAKING** (inside the repository): `RunContext.beforeModelCall()` becomes `reserveStep()`, which checks the stop rules and counts the step in one operation. `afterModelCall` and `afterRefusal` only add the reply's tokens.
- A reserved step stays counted when its call fails, with no tokens.
- A run is started as a workflow with `RunContext.startWorkflow(...)`, which takes no final-answer tool. `goalTool()` is empty for it, and stagnation does not apply to it.
- Each model call of a workflow run records its whole prompt and its reply.

Not in this change: a refused or invalid vote that does not end the run (the parallel variant's ticket), the cap on concurrent calls, child runs, the state machine (#93), and the fallback model's message count (harmless on Anthropic, see #112).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `run-budget`: a step is reserved before its call; a run may be a workflow, with no goal tool.
- `run-observability`: a workflow run's calls each record their whole prompt.

## Impact

- `platform-core`: `RunContext`, `StopRules`, `RunBudgetAdvisor`, `GuardAdvisor`, the glossary.
- `agents/research`: the hand-written loop calls `reserveStep()`. Its stop order, outcomes and recorded history stay as they are. One number changes: a run that ends because the model is unavailable now reports the step whose call failed, where it reported one fewer.
