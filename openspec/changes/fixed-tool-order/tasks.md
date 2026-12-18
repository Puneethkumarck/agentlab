## 1. Platform

- [x] 1.1 `AgentToolsTest` (sorted from mixed sources; duplicate name fails), then `AgentTools` in `platform-core`; verify: `AgentToolsTest` passes
- [x] 1.2 Violation fixture and test case for `toolsBuiltThroughAgentTools`, then the rule in `AgentArchitectureRules.agentRules`; verify: `AgentArchitectureRulesTest` passes

## 2. Research

- [x] 2.1 `PromptCachingBusinessTest` expects the sorted tool names in the request; `ResearchTools` uses `AgentTools.from`; verify: `PromptCachingBusinessTest` passes under `businessTest` and `businessTestHandWrittenLoop`, and research's architecture test passes
- [x] 2.2 Delete the `@Tool` order entry from `docs/agents/learnings.md`; verify: `make fast` passes
