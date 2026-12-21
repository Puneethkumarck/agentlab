## ADDED Requirements

### Requirement: No FunctionToolCallback in an agent
No class of an agent module SHALL depend on Spring AI's `FunctionToolCallback`, since it converts a tool's arguments outside its error handling and a malformed call then fails the run. The rule's message SHALL name the alternatives: a `@Tool` method built with `AgentTools.from`, or the platform's `FinalAnswerCallback`. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds a function tool
- **WHEN** a class in an agent module calls `FunctionToolCallback.builder`
- **THEN** `toolsAreNotFunctionCallbacks` fails naming that class and the alternatives

#### Scenario: Agent uses @Tool methods
- **WHEN** an agent's tools are `@Tool` methods built with `AgentTools.from`
- **THEN** the rule passes
