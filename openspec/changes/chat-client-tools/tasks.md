## 1. Platform

- [ ] 1.1 `AgentToolsTest`: the model receives the callbacks in the given order; then `AgentTools.passTo`

## 2. Rule

- [ ] 2.1 Violating fixtures and the test case first, then `toolsBuiltThroughAgentTools` refuses the deprecated methods and names `AgentTools.passTo`; verify: it fails on both adapters

## 3. Agents

- [ ] 3.1 Both adapters use `AgentTools.passTo`; verify: their `ArchitectureTest` passes and main code compiles without a removal warning
- [ ] 3.2 Delete the learnings archive entry; update the docs that name `toolCallbacks`
