## Why

`ResearchTools` builds the tools it sends to the model with Spring AI's `ToolCallbacks.from(...)`. That method gives a class's `@Tool` methods in reflection order, which the JVM does not fix (#68). The request's `tools` array is part of the prompt-cache prefix, so two runs of the application can send the same agent's tools in different orders and miss the cache. `PromptCachingBusinessTest` compares requests within one run, so it cannot see this (#70). Eleven more agents will build their tools the same way.

## What Changes

- **New platform-core helper `AgentTools.from(Object... sources)`.**
  - Each source is a `ToolCallback`, which is kept as it is, or an object with `@Tool` methods, which `ToolCallbacks.from` expands.
  - It returns the callbacks sorted by tool name.
  - It fails on a duplicate name, naming it.
- **`ResearchTools` builds its tools with `AgentTools.from`.** The model now gets them as `exchange_rate, final_answer, weather, wiki_page, wiki_search` in every run.
- **New shared architecture rule `toolsBuiltThroughAgentTools`.** It is part of `agentRules`.
  - No agent class may depend on `ToolCallbacks` or `MethodToolCallbackProvider`, whether by a call or a method reference.
  - No agent class may hand objects to `ChatClient`'s `tools(...)` or `defaultTools(...)`.
  - This turns the #68 learning into a check, and its learnings entry is deleted.
- **`AgentArchitectureTest` runs every rule in `agentRules`, one dynamic test per rule.** Before this, each agent module ran a hand-written list of rules. That list had missed `modelRepliesReadThroughModelReplies`, so the rule never ran on research, and it would have missed the new rule too.
- **Research's framework adapter passes its tools with `toolCallbacks`** instead of `tools((Object[]) ...)`.
- **A research business test reads the request's `tools` and expects the sorted names.**

## Capabilities

### New Capabilities

### Modified Capabilities
- `platform-tool-errors`: agents build their tools through `AgentTools`, so tools reach the model sorted by name.
- `architecture-rules`: agents may not build tools straight from Spring AI's reflection-order helpers.

## Impact

- `platform-core`: new `com.agentlab.platform.tool.AgentTools` and its unit test.
- `platform-test`: one rule in `AgentArchitectureRules`, with violation fixtures and a test case; `AgentArchitectureTest` runs all of `agentRules`.
- `agents/research`: `ResearchTools`, and an assertion in `PromptCachingBusinessTest`.
- `docs/agents/learnings.md`: the `@Tool` order entry is removed.
