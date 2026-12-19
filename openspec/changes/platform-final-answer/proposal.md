## Why

Agent 1's final-answer tool, its one repair and its reminder live inside the research module, so the team Slack agent (#142) cannot use them. The mechanics are not about research; only the answer's shape, its rules and its texts are.

## What Changes

- `platform-core` gets a package `com.agentlab.platform.answer` with the final-answer tool, the answer of one run, the one repair and the reminder. Each agent supplies its answer type, validator, tool description, error code and fix texts.
- Both of agent 1's loops use it. Its HTTP behaviour, the tool definition the model sees and every text it gets stay the same, with one fix: `final_answer` arguments that cannot be read now get the repair `research-api` promises, where the run failed with a 500.
- The research classes that held the mechanics are deleted, and their unit tests move to the platform.

## Capabilities

### New Capabilities
- `platform-final-answer`: how a tool-loop agent records, checks and repairs a typed final answer.

### Modified Capabilities

None. `research-api` keeps its requirements.

## Impact

`platform-core` (new package, build description, `CONTEXT.md`) and `agents/research` (`infrastructure/engine` and `infrastructure/config`). No dependency, setting or API changes.
