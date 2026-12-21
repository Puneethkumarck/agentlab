## Why

Both `ChatClient` agents pass their tools with `toolCallbacks(ToolCallback...)`, which Spring AI deprecated in 2.0.0 and removes in 3.0.0. Its replacement, `tools(Object...)`, is refused by `toolsBuiltThroughAgentTools`, because it expands `@Tool` objects in reflection order and so changes the cached prompt prefix between runs (#70). The rule currently steers agents to the method that goes away (#237).

## What Changes

- `platform-core`'s `AgentTools.passTo(request, tools)` hands ready-made callbacks to a `ChatClient` request through `tools(...)`. Its parameter type is `ToolCallback`, so no `@Tool` object gets through it. In 2.1.1 the deprecated method does nothing but call `tools(...)`, so requests do not change.
- `ToolLoopAnswerAdapter` and `FrameworkLoopResearchAdapter` use it.
- `toolsBuiltThroughAgentTools` also refuses `ChatClient`'s `toolCallbacks(...)` and `defaultToolCallbacks(...)`, and its message names `AgentTools.passTo`.
- The learnings archive entry that accepted the warning is deleted.

Loosening the rule to allow `tools(...)` for callbacks was rejected: the parameter is `Object`, so ArchUnit cannot tell a callback from a `@Tool` object.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `architecture-rules`: the rule about how agents pass their tools.

## Impact

- `platform-core`, `platform-test`, and one class each in `agents/repodesk` and `agents/research`. No prompt, model or tool definition changes, so no recording or eval is refreshed.
