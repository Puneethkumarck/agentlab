## Why

Spring AI's `FunctionToolCallback` converts a tool's arguments outside its error handling. Arguments the model gets wrong then fail the whole run instead of reaching the model as a tool error (#137, `docs/upstream/spring-ai-function-tool-arguments-escape.md`). A learnings entry warns about it; a check makes the warning unnecessary (#159).

## What Changes

- A shared architecture rule fails when a class of an agent module depends on `FunctionToolCallback`, and names the two ways that work: a `@Tool` method built with `AgentTools.from`, or the platform's `FinalAnswerCallback`.
- The learnings entry is deleted.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `architecture-rules`: the new rule.

## Impact

- `platform-test`: the rule, a violating fixture, a test case. Every agent module runs it through `agentRules`; no agent code uses the class today. `platform-core`'s `FinalAnswerCallback` uses it with its own error handling and is not an agent module.
