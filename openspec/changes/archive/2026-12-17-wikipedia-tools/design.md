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

  A `missing` page, or 404, is not found. An `invalid` or `special` page, or a title holding `|`, is an invalid argument. A 429, 5xx or timeout is a server error; other 4xx is a client error. The search and title values go in as URI variables, so `+`, `&` and `{}` are encoded, retried as for Frankfurter. Base URL `application.clients.wikipedia.url`, from `WIKIPEDIA_URL`. The User-Agent comes from config (`WIKIPEDIA_USER_AGENT`), as Wikimedia's policy asks.
- **Extract bounding in the domain.** `WikipediaExtract.bounded(text, maxChars)` keeps text up to the cap, cut back to the last paragraph end, sentence end or space, each only within the second half of the cap so an early boundary does not discard most of the allowance, and records whether it truncated. The default is 8,000 characters, far under AG-T8's 100 KB. The adapter returns the raw extract and the tool bounds it before returning, so nothing unbounded reaches the model (AG-C3).
- **Sources.** `WikipediaSource(provider, title, url, revisionId, fetchedAt)` joins the sealed `Source`. Only `wiki_page` adds a source. Search snippets are leads, not facts.
- **Tool error results.** `ToolErrorProcessor implements ToolExecutionExceptionProcessor` maps each domain exception to a code and to advice on what to change, and returns `{"error":{"code":...,"message":...,"fix":...}}`. Codes go in `infrastructure/engine/ToolErrorCodes`, range 0101–0199, not in `application/controller/ErrorCodes`: the layering rule bars infrastructure from reading application, the processor is a Spring AI SPI that lives in infrastructure, and these codes never reach an HTTP response. `ErrorCodes` keeps 0001–0099 for API responses, so the ranges do not overlap:
  - 0101 invalid argument (unknown currency, blank query or title)
  - 0102 not found
  - 0103 source unavailable
  - 0104 source rejected the request
  - 0105 unusable response
  - 0106 unknown tool
  - 0107 any other tool failure

  The message is the domain exception's own, which carries no response body.
- **Unknown tool.** `UnknownToolResolver implements ToolCallbackResolver` returns, for any name, a callback whose result is the 0106 error naming the tools on offer. Spring AI consults a resolver only when `spring.ai.tools.resolution.fallback.enabled` is true, so the agent sets it. That property makes any resolvable tool callable, which is safe here only because `UnknownToolResolver` replaces the default resolver and never returns a real tool. Tools in the prompt's options are found first, so the resolver only sees names nobody offered. A blank name gets the same result under the placeholder name `(blank)`.
- **Caching.** Spring `@Cacheable` on the adapters (`wikipedia-search`, `wikipedia-page`, `exchange-rate`), with a `CaffeineCacheManager` built from `application.cache.specs.<name>`: a TTL and either a maximum entry count or, for article text, a maximum total of characters. Startup fails when a tool cache has no spec. Keys are the method arguments. A failed call throws and is not cached. The adapter stamps `fetchedAt` into the value it returns, so a cache hit reports when the data was really fetched; for exchange rates this moves the stamp from `ExchangeRateLookup` into the Frankfurter adapter.
- **API sources are polymorphic.** `SourceResponse` is a sealed interface with `@JsonTypeInfo(property = "kind")`. The exchange-rate shape is unchanged, and the new `wikipedia` shape is `title`, `url`, `revisionId`, `fetchedAt`.
- **Prompt `research-system` v2** names the three tools and when not to use each. v1 stays in the registry.
