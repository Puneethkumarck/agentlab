# platform-tool-errors Specification

## Purpose

What the model reads when a tool call fails, which tools it gets and in what order, and what the log says about failed calls and repairs.

## Requirements

### Requirement: Tool error result
`platform-core` SHALL provide the tool error result the model reads, `{"error":{"code","message","fix"}}`, and codes of the form `AGL-<PREFIX>-NNNN` built from an agent's prefix of capital letters. The generic codes SHALL be 101 invalid argument, 102 not found, 103 source unavailable, 104 source rejected, 105 unusable response, 106 unknown tool and 107 failed; an agent's own codes SHALL be numbers in 101–199, above the generic ones by convention (research's 108).

#### Scenario: Codes from a prefix
- **WHEN** an agent builds its codes from the prefix `RES`
- **THEN** the not-found code is `AGL-RES-0102` and its own code 108 is `AGL-RES-0108`

#### Scenario: Number out of range
- **WHEN** an agent asks for code 4 or 200
- **THEN** it fails naming the number

#### Scenario: Prefix not capital letters
- **WHEN** an agent builds codes from `res` or an empty prefix
- **THEN** it fails naming the prefix

### Requirement: Tool exceptions map through the agent's rules
When an agent defines its codes, `platform-core` SHALL turn a tool's exception into a tool error result through the agent's ordered rules (from one or more rule beans, in bean order), each naming exception types, a code and a fix: the first rule whose type matches gives the code and fix, with the exception's message masked for PII. An exception no rule matches SHALL give code 107 with the message "The <tool> tool failed" and a fix to check the arguments, and SHALL be logged as a warning.

#### Scenario: Matched exception
- **WHEN** a tool throws an exception a rule names
- **THEN** the model receives that rule's code and fix, and the exception's message with PII masked

#### Scenario: Unmatched exception
- **WHEN** a tool throws an exception no rule names
- **THEN** the model receives code 107, "The <tool> tool failed", and no detail of the exception

### Requirement: Unknown tool names the registered tools
When an agent defines its codes, a tool name the request does not hold SHALL get a result with code 106, "There is no tool named <name>", and a fix listing, sorted by name (Java `String` order, so lower snake_case names sort alphabetically) and without duplicates, the names of the tools the agent registers as `ToolCallbackProvider` and `ToolCallback` beans. A blank name SHALL get the same result, under the definition name `(blank)`.

#### Scenario: Unknown name
- **WHEN** the model calls `teleport` in an agent that registers `b` and then `a`
- **THEN** it receives code 106, "There is no tool named teleport" and "Use only these tools: a, b."

#### Scenario: Same text every run
- **WHEN** one provider gives its tools in a different order from one run to the next
- **THEN** the fix text is the same in every run

### Requirement: Unknown-tool resolver fails startup when it cannot work
Startup SHALL fail, naming what to set, when the platform's resolver is active and `spring.ai.tools.resolution.fallback.enabled` is not true, or when the agent registers no tool beans for it to name.

#### Scenario: Fallback off
- **WHEN** an agent defines its codes and leaves tool resolution fallback off
- **THEN** startup fails naming `spring.ai.tools.resolution.fallback.enabled`

#### Scenario: No tool beans
- **WHEN** an agent defines its codes and registers no `ToolCallbackProvider` or `ToolCallback` bean
- **THEN** startup fails saying to register the agent's tools as such a bean

### Requirement: Tool error wiring backs off
The platform's processor and resolver SHALL be created only when the agent defines a `ToolErrorCodes` bean, and SHALL back off when the agent defines its own `ToolExecutionExceptionProcessor` or `ToolCallbackResolver`.

#### Scenario: No codes
- **WHEN** an application defines no `ToolErrorCodes` bean
- **THEN** it has no platform tool error processor or unknown-tool resolver

#### Scenario: Agent's own processor
- **WHEN** the agent defines its own `ToolExecutionExceptionProcessor`
- **THEN** the platform's processor is not created and the resolver still is

### Requirement: Agent tools in a fixed order
`platform-core` SHALL provide `AgentTools.from(Object... sources)`, which takes `ToolCallback`s, `ToolCallbackProvider`s and objects with `@Tool` methods and returns their callbacks sorted by tool name (Java `String` order). It SHALL fail, naming the tool, when two sources give the same tool name. An agent SHALL send its tools to the model in the order `AgentTools` returns.

#### Scenario: Sorted whatever the source order
- **WHEN** `AgentTools.from` gets a callback `search`, then an object whose `@Tool` methods are `page` and `answer`
- **THEN** it returns the callbacks `answer`, `page`, `search`

#### Scenario: Provider among the sources
- **WHEN** `AgentTools.from` gets a provider of `search` and `answer`, then a callback `page`
- **THEN** it returns the callbacks `answer`, `page`, `search`

#### Scenario: Duplicate tool name
- **WHEN** two sources both give a tool named `search`
- **THEN** `AgentTools.from` fails naming `search`

#### Scenario: Research sends its tools sorted
- **WHEN** the research agent calls the model
- **THEN** the request's `tools` are `exchange_rate`, `final_answer`, `weather`, `wiki_page`, `wiki_search`, in that order, under both loops

### Requirement: The log of a tool error holds no message
A tool error SHALL be logged with the tool, the code and the exception's type, and without its message, which can repeat what a person asked or what a source says. The name of a tool that does not exist SHALL NOT be logged either, since the model made it up.

#### Scenario: Tool error logged
- **WHEN** a tool fails with a message that repeats its query
- **THEN** the log names the tool and the code and does not hold the query

#### Scenario: Unknown tool logged
- **WHEN** the model calls a tool that does not exist
- **THEN** the log holds code 106 and not the name

### Requirement: The log of a repair holds no text of the answer
When a final answer is sent back for repair, the log SHALL hold the run's ID and the number of problems, and not the problems, which can quote the answer.

#### Scenario: Answer with a foreign link
- **WHEN** an answer is sent back because of a link
- **THEN** the log does not hold the link
