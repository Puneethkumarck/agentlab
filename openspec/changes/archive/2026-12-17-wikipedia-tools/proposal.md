## Why

The research agent can answer only exchange-rate questions. Spec #1 gives it Wikipedia as a second source, and #5 asks for the two tools that read it: search, then read one article. A tool failure or a made-up tool name currently crashes the run. Spring AI 2.1 throws `IllegalStateException: No ToolCallback found for tool name` on an unknown name, and an error result carries only the exception message, with no code.

## What Changes

- `wiki_search(query)`: titles and short plain-text snippets from English Wikipedia.
- `wiki_page(title)`: a plain-text extract with its URL and revision ID. Domain code bounds the extract to a configured size before it enters context. Each page read adds a Wikipedia source to the run.
- Every tool error goes back to the model as a readable JSON result with its own `AGL-RES-01NN` code and what to change. An unknown tool name gets one too, and the run continues.
- Each tool has a timeout. Results are cached per argument set in Caffeine, with a TTL configured per cache (Wikipedia search, Wikipedia page, exchange rate).
- The API's source response becomes polymorphic on `kind` (`exchange_rate`, `wikipedia`).
- The system prompt lists the three tools.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `research-api`: Wikipedia tools and sources, tool error results, tool caching.

## Impact

`agents/research`: domain (`WikipediaSource`, extract bounding, Wikipedia port), infrastructure (Wikipedia adapter, two tools, the error processor, the unknown-tool resolver, caches), the API source model, the system prompt (v2), and tests at each tier.
