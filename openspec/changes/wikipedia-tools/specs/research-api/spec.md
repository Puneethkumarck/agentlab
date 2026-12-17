## ADDED Requirements

### Requirement: Wikipedia search tool
`wiki_search(query)` SHALL return up to a configured number of English Wikipedia titles, each with a short plain-text snippet. It SHALL NOT add a source.

#### Scenario: Search
- **WHEN** the model calls `wiki_search` with "Lisbon Oceanarium"
- **THEN** it gets titles with their snippets, with the HTML markup removed

### Requirement: Wikipedia page tool
`wiki_page(title)` SHALL return a plain-text extract of the English Wikipedia article, bounded to a configured size before it enters context, with the article's URL and revision ID. Each read SHALL add a Wikipedia source to the run: provider, title, URL, revision ID and the time the article was fetched from Wikipedia, which for a cached article is the time of the original fetch.

#### Scenario: Topic question answered
- **WHEN** a person asks "When was the Lisbon Oceanarium opened?" and the model calls `wiki_search`, `wiki_page` and then `final_answer` citing source 0
- **THEN** the response is 200 `ANSWERED`, and the report's source 0 is the article with its URL and revision ID

#### Scenario: Long article
- **WHEN** an article's extract is longer than the cap
- **THEN** the tool returns at most the cap, cut at the last paragraph end, sentence end or space in the second half of the cap (a hard cut when there is none), and says it was truncated

### Requirement: Tool errors are results
A failing tool call SHALL come back to the model as a readable result holding its own `AGL-RES-01NN` code, the message and what to change, and the run SHALL continue. An unknown tool name SHALL get such a result too.

#### Scenario: Source unavailable
- **WHEN** Wikipedia answers 5xx on every attempt of a `wiki_page` call
- **THEN** the model receives a result with code `AGL-RES-0103`, and the next model call goes ahead

#### Scenario: Missing argument
- **WHEN** the model calls `wiki_page` with no `title`
- **THEN** the model receives a result with code `AGL-RES-0101`

#### Scenario: Unknown tool
- **WHEN** the model calls a tool named `teleport`
- **THEN** the model receives a result with code `AGL-RES-0106` naming the offered tools, and the run continues

### Requirement: Tool timeouts and caching
Each tool's HTTP client SHALL have a connect and read timeout. Each tool's results SHALL be cached per argument set, with a TTL configured per tool.

#### Scenario: Repeated call
- **WHEN** the same `wiki_page` title is read twice within the TTL
- **THEN** Wikipedia is called once, and both reads report the time of that one fetch
