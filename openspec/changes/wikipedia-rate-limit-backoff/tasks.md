# Tasks

## 1. User-Agent

- [x] 1.1 Drop the `user-agent` override from `WikipediaAdapterIntegrationTest` and add a request-shape test asserting `AgentLabResearchBot/0.1 (https://github.com/Puneethkumarck/agentlab)` on a search request; see it fail.
- [x] 1.2 Change the default in `application.yml` (`WIKIPEDIA_USER_AGENT` still overrides it); the test passes.

## 2. Rate-limit-aware retry

- [x] 2.1 Add `rateLimitDelay` and `rateLimitMaxWait` to `ClientProperties.Wikipedia` with defaults 1s and 5s in `application.yml`, and set test values in `WikipediaAdapterIntegrationTest`; verify the module compiles.
- [x] 2.2 Add WireMock tests to `WikipediaAdapterIntegrationTest`: 429 then the page; `Retry-After: 1` (gap ≥ 1 s); a `Retry-After` HTTP-date 1 s after the fixed clock (gap ≥ 1 s); `Retry-After` over the maximum (1 request); no or unusable `Retry-After` (gap ≥ the rate-limit delay, which is longer than the longest 5xx backoff); and 429, 503, 429 (exactly 3 requests). Run them and see them fail.
- [x] 2.3 Add `WikipediaServerException.rateLimited(request, retryAfter, cause)` with `rateLimited()` and `retryAfter()`, and parse `Retry-After` (seconds or RFC 1123 date against the clock; invalid, negative or past counts as absent) in `WikipediaAdapter`.
- [x] 2.4 Replace `@Retryable` on `search` and `page` with a per-call `RetryTemplate` and a stateful `RetryPolicy` whose backoff reads the last failure (Retry-After, rate-limit delay × 2^n, or the 5xx backoff; stop after 2 retries; fail at once over the maximum). The new and existing `WikipediaAdapterIntegrationTest` tests and `WikipediaQuestionBusinessTest` pass.
- [x] 2.5 Run `make fast` and see it exit 0.

## Workflow follow-up

- After merge: `gh workflow run eval`, count `Wikipedia rate-limited` in its log, and comment the count on #75 against the baseline of 12.
