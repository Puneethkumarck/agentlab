## ADDED Requirements

### Requirement: Tools built through AgentTools
No class of an agent module SHALL call Spring AI's `ToolCallbacks.from` or `MethodToolCallbackProvider.builder()`; agents build their tools with `AgentTools.from`, whose order does not depend on reflection. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds tools from Spring AI directly
- **WHEN** a class in an agent module calls `ToolCallbacks.from`
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent builds tools through AgentTools
- **WHEN** an agent's classes build their tools only with `AgentTools.from`
- **THEN** the rule passes
