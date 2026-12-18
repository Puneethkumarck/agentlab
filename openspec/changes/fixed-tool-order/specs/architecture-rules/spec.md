## ADDED Requirements

### Requirement: Tools built through AgentTools
No class of an agent module SHALL depend on Spring AI's `ToolCallbacks` or `MethodToolCallbackProvider`, by call or method reference. No class SHALL pass objects to `ChatClient`'s `tools(Object...)` or `defaultTools(Object...)`, since Spring AI expands `@Tool` objects there in reflection order. Agents SHALL build their tools with `AgentTools.from` and pass them with `toolCallbacks`. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds tools from Spring AI directly
- **WHEN** a class in an agent module calls `ToolCallbacks.from` or `MethodToolCallbackProvider.builder()`, or references `ToolCallbacks::from`
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent hands a tool object to ChatClient
- **WHEN** a class calls `tools(...)` on a `ChatClient` request or `defaultTools(...)` on a `ChatClient` builder
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent builds tools through AgentTools
- **WHEN** an agent's classes build their tools only with `AgentTools.from` and pass them with `toolCallbacks`
- **THEN** the rule passes

### Requirement: Every shared agent rule runs in each agent module
`AgentArchitectureTest` SHALL check every rule `agentRules` returns, as one dynamic test per rule, so a rule added to `agentRules` runs in every agent module's fast gate without a hand-written test.

#### Scenario: A rule is added to agentRules
- **WHEN** a rule is added to `agentRules`
- **THEN** each agent module's `ArchitectureTest` runs it, under the rule's description
