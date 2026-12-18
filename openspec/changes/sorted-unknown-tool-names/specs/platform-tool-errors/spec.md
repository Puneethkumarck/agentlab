## MODIFIED Requirements

### Requirement: Unknown tool names the registered tools
When an agent defines its codes, a tool name the request does not hold SHALL get a result with code 106, "There is no tool named <name>", and a fix listing, sorted by name (Java `String` order, so lower snake_case names sort alphabetically) and without duplicates, the names of the tools the agent registers as `ToolCallbackProvider` and `ToolCallback` beans. A blank name SHALL get the same result, under the definition name `(blank)`.

#### Scenario: Unknown name
- **WHEN** the model calls `teleport` in an agent that registers `b` and then `a`
- **THEN** it receives code 106, "There is no tool named teleport" and "Use only these tools: a, b."

#### Scenario: Same text every run
- **WHEN** one provider gives its tools in a different order from one run to the next
- **THEN** the fix text is the same in every run
