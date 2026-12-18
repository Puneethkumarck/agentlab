## ADDED Requirements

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
