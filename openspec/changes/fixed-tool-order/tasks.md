## 1. Platform

- [x] 1.1 `AgentToolsTest` (sorted from mixed sources; duplicate name fails), then `AgentTools` in `platform-core`; verify: `AgentToolsTest` passes
- [x] 1.2 Violation fixture and test case for `toolsBuiltThroughAgentTools`, then the rule in `AgentArchitectureRules.agentRules`; verify: `AgentArchitectureRulesTest` passes

## 2. Research

- [x] 2.1 `PromptCachingBusinessTest` expects the sorted tool names in the request; `ResearchTools` uses `AgentTools.from`; verify: `PromptCachingBusinessTest` passes under `businessTest` and `businessTestHandWrittenLoop`, and research's architecture test passes
- [x] 2.2 Delete the `@Tool` order entry from `docs/agents/learnings.md`; verify: `make fast` passes

## 3. Review fixes

- [x] 3.1 Violation fixtures for `MethodToolCallbackProvider.builder()`, `ToolCallbacks::from`, `ChatClient.tools(...)` and `defaultTools(...)`; the rule widened to dependencies and those calls; verify: `AgentArchitectureRulesTest` passes
- [x] 3.2 `AgentArchitectureTest` runs every rule of `agentRules`; research's framework adapter passes `toolCallbacks`; verify: research's `ArchitectureTest` and `CompliantModuleArchitectureTest` pass
- [x] 3.3 `AgentTools.from` takes `ToolCallbackProvider`s; the business test checks the tools of every request; verify: `AgentToolsTest` and `PromptCachingBusinessTest` under both loops pass
