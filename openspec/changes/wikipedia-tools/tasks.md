## 1. Domain

- [ ] 1.1 `WikipediaExtract.bounded` unit tests first: under the cap unchanged, cut at a paragraph, at a sentence, hard cut with no boundary; then the code
- [ ] 1.2 `WikipediaSource`, `WikipediaProvider` port (search, page), `WikipediaLookup` (validates arguments, bounds the extract, builds the source with the clock); unit tests first; domain exceptions for invalid argument and page not found

## 2. Infrastructure

- [ ] 2.1 Wikipedia adapter integration tests first against WireMock (search, page, missing page, 5xx retried, 4xx, timeout); then the adapter with timeouts, retries and MapStruct mapping
- [ ] 2.2 Caches: integration test that a second identical call reaches WireMock once, for each adapter; then the cache configuration
- [ ] 2.3 `wiki_search` and `wiki_page` tools; `ToolErrorProcessor` and `UnknownToolResolver` with unit tests first; tool error codes in `ErrorCodes`
- [ ] 2.4 Polymorphic `SourceResponse`; mapper; controller integration test for a Wikipedia source
- [ ] 2.5 Prompt `research-system` v2, selected in config

## 3. Business tests

- [ ] 3.1 Business tests first: a topic question answered with a citation to the fetched article; a 5xx page read answered with a coded error result and the run continuing; an unknown tool name answered with a coded error result and the run continuing
- [ ] 3.2 Run the integration and business test classes written here, then `make fast`
