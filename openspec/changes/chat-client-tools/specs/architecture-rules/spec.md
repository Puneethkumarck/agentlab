## MODIFIED Requirements

### Requirement: Tools built through AgentTools
No class of an agent module SHALL depend on Spring AI's `ToolCallbacks` or `MethodToolCallbackProvider`, by call or method reference. No class SHALL pass objects to `ChatClient`'s `tools(Object...)` or `defaultTools(Object...)`, since Spring AI expands `@Tool` objects there in reflection order, and no class SHALL call an overload of its `toolCallbacks(...)` or `defaultToolCallbacks(...)`, which Spring AI removes in 3.0.0. Agents SHALL build their tools with `AgentTools.from` and pass them to a `ChatClient` request with `AgentTools.passTo`, which takes `ToolCallback`s only and keeps their order. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds tools from Spring AI directly
- **WHEN** a class in an agent module calls `ToolCallbacks.from` or `MethodToolCallbackProvider.builder()`, or references `ToolCallbacks::from`
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent hands a tool object to ChatClient
- **WHEN** a class calls `tools(...)` on a `ChatClient` request or `defaultTools(...)` on a `ChatClient` builder
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent uses a deprecated ChatClient method
- **WHEN** a class calls any overload of `toolCallbacks(...)` on a `ChatClient` request or of `defaultToolCallbacks(...)` on a `ChatClient` builder
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class and `AgentTools.passTo`

#### Scenario: Agent builds tools through AgentTools
- **WHEN** an agent's classes build their tools only with `AgentTools.from` and pass them with `AgentTools.passTo`
- **THEN** the rule passes

#### Scenario: Tools keep their order
- **WHEN** callbacks sorted by name are passed with `AgentTools.passTo`
- **THEN** the model receives their definitions in that order
