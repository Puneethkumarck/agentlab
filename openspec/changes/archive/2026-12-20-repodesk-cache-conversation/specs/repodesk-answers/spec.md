## ADDED Requirements

### Requirement: The conversation of a run is cached
Every request of a run to an Anthropic model SHALL carry a cache mark on the system prompt, the last tool definition, the last user message and the last tool result, and no others. Each request SHALL start with the messages of the request before it, unchanged.

#### Scenario: Several steps
- **WHEN** a run looks things up twice and then answers
- **THEN** each request starts with the messages of the one before, its last question and its last tool result carry a mark, and it has at most four marks

#### Scenario: Near the limit
- **WHEN** a run gets a finish notice and calls the model again
- **THEN** the next request holds the notice at the same place, and has at most four marks

#### Scenario: Cost of cached tokens
- **WHEN** a reply reports tokens read from and written to the cache
- **THEN** the run's cost counts each at its own price, and the token budget counts all of them
