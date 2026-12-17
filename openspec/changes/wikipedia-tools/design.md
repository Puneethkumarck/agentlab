## Context

#4 built the exchange-rate path through Spring AI 2.1's `ToolCallingAdvisor`. Spring AI's tool-calling autoconfiguration builds its `ToolCallingManager` from a `ToolCallbackResolver` bean and a `ToolExecutionExceptionProcessor` bean, each `@ConditionalOnMissingBean`. A probe on 2.1.0 showed that an unknown tool name throws `IllegalStateException: No ToolCallback found for tool name` out of the loop.

## Goals / Non-Goals

**Goals:** answer a Wikipedia topic question with a citation to the fetched article (its URL and revision); typed, coded tool errors that never crash the run; a timeout and cache for every tool.

**Non-Goals:**
- weather (#6);
- not found and repair (#7);
- the one enforcement point with budgets (#8);
- fencing tool output (#10);
- recorded rather than scripted WireMock responses (#14).

## Decisions

- **MediaWiki Action API.** `GET /w/api.php`, `formatversion=2`:
  - search is `list=search` (`srlimit` from config), with the snippet's HTML tags removed in the adapter;
  - page is `prop=extracts|info|revisions` with `explaintext`, `inprop=url`, `rvprop=ids` and `redirects`.

  A `missing` page, or 404, is not found. Other 4xx is a client error. 5xx or a timeout is a server error, retried as for Frankfurter. Base URL `application.clients.wikipedia.url`, from `WIKIPEDIA_URL`. The User-Agent comes from config (`WIKIPEDIA_USER_AGENT`), as Wikimedia's policy asks.
- **Extract bounding in the domain.** `WikipediaExtract.bounded(text, maxChars)` keeps text up to the cap, cut back to the last paragraph or sentence end inside it when there is one, and records whether it truncated. The default is 8,000 characters, far under AG-T8's 100 KB. The adapter returns the raw extract and the tool bounds it before returning, so nothing unbounded reaches the model (AG-C3).
- **Sources.** `WikipediaSource(provider, title, url, revisionId, fetchedAt)` joins the sealed `Source`. Only `wiki_page` adds a source. Search snippets are leads, not facts.
- **Tool error results.** `ToolErrorProcessor implements ToolExecutionExceptionProcessor` maps each domain exception to a code and to advice on what to change, and returns `{"error":{"code":...,"message":...,"fix":...}}`. Codes go in `ErrorCodes`:
  - 0101 invalid argument (unknown currency, blank query or title)
  - 0102 not found
  - 0103 source unavailable
  - 0104 source rejected the request
  - 0105 unusable response
  - 0106 unknown tool
  - 0107 any other tool failure

  The message is the domain exception's own, which carries no response body.
- **Unknown tool.** `UnknownToolResolver implements ToolCallbackResolver` returns, for any name, a callback whose result is the 0106 error naming the tools on offer. The tools passed in the prompt's options are found before the resolver is asked, so it only sees names nobody offered.
- **Caching.** Spring `@Cacheable` on the adapters (`wikipedia-search`, `wikipedia-page`, `exchange-rate`), with a `CaffeineCacheManager` built from `application.cache.<name>.ttl` and a maximum size. Keys are the method arguments. A failed call throws and is not cached.
- **API sources are polymorphic.** `SourceResponse` is a sealed interface with `@JsonTypeInfo(property = "kind")`. The exchange-rate shape is unchanged, and the new `wikipedia` shape is `title`, `url`, `revisionId`, `fetchedAt`.
- **Prompt `research-system` v2** names the three tools and when not to use each. v1 stays in the registry.
