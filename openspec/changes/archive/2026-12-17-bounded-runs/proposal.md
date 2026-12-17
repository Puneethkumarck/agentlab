# Proposal

## Why

Issue #8: a run today can loop until the model stops on its own. AG-L1 to AG-L3 require every run to be bounded by a run budget (10 steps, 60,000 tokens, 120 s by default) and to end with a typed outcome, its own error code and the run ID when a limit is hit, never with a partial answer or an exception.

## What Changes

- `platform-core`'s Spring-free run package gains `RunBudget`, the stop outcomes (`STEP_LIMIT`, `BUDGET_EXHAUSTED`, `TIMEOUT`, `STAGNATED`), the step and tool-call types, the pure `StopRules`, and a typed `RunContext` that tracks steps, tokens, elapsed time and the previous step's tool calls.
- `platform-core` gains `RunBudgetAdvisor`, a `CallAdvisor` ordered after the tool-calling advisor, which applies the stop rules before and after every model call of the framework loop and ends the loop without an exception.
- The research agent builds each run's budget from `research.run.*` config, carries the platform run context in its own run context, and maps a stopped run to a 200 response with the outcome, codes `AGL-RES-0006` to `0009` and the run ID, and no report.
- `platform-test`'s `AnthropicStubs` gains a usage-carrying reply and a delayed reply, for budget and timeout tests.

## Capabilities

### New Capabilities
- `run-budget`: the run budget, the stop rules and their order, and the advisor that enforces them on every model call.

### Modified Capabilities
- `research-api`: a run stopped by a limit returns 200 with its outcome, error code and run ID, and no report; the limits are configurable.

## Impact

- `platform-core`: `com.agentlab.platform.run` (new types, `RunOutcome` values), new `com.agentlab.platform.advisor` package.
- `platform-test`: `AnthropicStubs`.
- `agents/research`: `ResearchProperties`, `application.yml`, the engine's run context, adapter and reminder advisor, `ResearchRun`, `ResearchMapper`, `ErrorCodes`, `ERRORS.md`.
