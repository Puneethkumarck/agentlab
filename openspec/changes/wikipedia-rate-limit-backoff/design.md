# Design

## Context

`WikipediaAdapter.search` and `page` are retried by Spring's `@Retryable(includes = WikipediaServerException.class, maxRetries = 2, delay = 200, multiplier = 2, maxDelay = 2000, jitter = 100)`, as `architecture-standards.md` (Retries on reads) prescribes. A 429 is turned into a `WikipediaServerException` and gets the same 200 ms / 400 ms backoff as a 5xx.

Spring Framework 7.1's `@Retryable` accepts only fixed delay settings. Its `BackOffExecution.nextBackOff()` never receives the exception that failed, so the annotation cannot wait for a delay a response asks for. `RetryTemplate` calls `RetryPolicy.shouldRetry(Throwable)` immediately before `nextBackOff()` on the same thread, and `RetryTemplate.invoke(Supplier)` rethrows the last `RuntimeException` unwrapped.

Wikimedia's User-Agent policy asks for `<client name>/<version> (<contact information>) <library>/<version>`. It accepts a website as the contact, asks automated clients to include "bot", and says generic agents may be blocked. Its API usage guidelines require clients to follow any instruction to delay further requests. Neither page names 429, `Retry-After` or numeric limits.

## Goals / Non-Goals

**Goals:**
- One retry loop per call, so 429s, 5xx responses and timeouts together make at most 3 attempts.
- A 429 waits at least as long as the server asks, or fails at once when the server asks for longer than the run can afford.

**Non-Goals:**
- Retry changes for Frankfurter and Open-Meteo. Their adapters keep `@Retryable`, and the Open-Meteo timeout is out of scope (#75).
- Throttling requests before a 429 arrives, such as a client-side rate limiter.

## Decisions

### A per-call `RetryTemplate` replaces `@Retryable` on the Wikipedia adapter

Each `search` and `page` call builds a `RetryTemplate` around a new `RetryPolicy` instance. In `shouldRetry` the policy records the failure and accepts only a `WikipediaServerException` that may be retried. Its `BackOffExecution` reads that recorded failure:
- a 429 with `Retry-After` waits that long, plus 0 to 100 ms of jitter (jitter only adds);
- a 429 without a usable `Retry-After` waits `rate-limit-delay × 2^retry`, capped at `rate-limit-max-wait`;
- anything else waits 200 ms × 2^retry, capped at 2 s, plus 0 to 100 ms, as today;
- after 2 retries the execution returns `STOP`.

The policy is created per call because it holds state: one shared policy would let concurrent calls read each other's failures. The work is wrapped in `RetryTemplate.invoke`, so callers and the existing tests still see `WikipediaServerException` and the other typed exceptions unchanged. `@Cacheable` stays on the methods, outside the retry.

This departs from the standard's `@Retryable` line for one reason: the annotation cannot vary its delay by response. ADR-0001 records the departure (owner's decision, 2026-12-18). `ModelFallbackAdvisor` in `platform-core` sets the precedent for a programmatic `RetryTemplate`. The bound and the retried errors still follow AG-M8.

**Alternatives considered:**
- Keep `@Retryable` and sleep in `fetch` before throwing on a 429. This also sleeps after the last attempt, and the adapter cannot tell which attempt it is on.
- Retry 429s in an inner loop under `@Retryable`. The attempts multiply: 429, 503, 429 would reach 4 or more requests, breaking AG-M8.
- Use a `ThreadLocal` hint read by a shared `BackOff`. It is hidden state for something a per-call object does plainly.
- Write the loop by hand. That would duplicate `RetryTemplate`'s bounding, interrupt handling and unwrapping.

### When `Retry-After` exceeds the maximum wait, fail without retrying

Waiting less than the server asked would break Wikimedia's guideline to follow delay instructions. Waiting longer than the maximum (5 s by default) would spend the run's 120 s budget on one tool call. So a 429 whose `Retry-After` exceeds `rate-limit-max-wait` is not retried. The model receives `AGL-RES-0103` (source unavailable) at once and can answer from the sources it already has.

Worst case per call: 3 read timeouts of 5 s, plus 2 waits of at most 5 s, is 25 s. A `Retry-After` with more digits than a `long` holds counts as over the maximum.

### The rate-limit details travel on `WikipediaServerException`

Domain exception constructors are private (`AgentArchitectureRules.domainExceptionConstructorsArePrivate`), so there is no subclass. A new factory, `WikipediaServerException.rateLimited(request, retryAfter, cause)`, sets a nullable `Duration retryAfter` and a `rateLimited` flag, which the retry policy reads. The message, `Wikipedia is unavailable for the <request> request`, and the tool-error rule that maps it (`AGL-RES-0103`) stay as they are.

### Parse `Retry-After` in the adapter

The adapter reads `Retry-After` from the 429's response headers:
- digits are seconds;
- anything else is parsed as an RFC 1123 date and measured against the adapter's `Clock`, so tests with the fixed clock are deterministic;
- a negative value, a date in the past or an unparsable value counts as absent, and the fallback delay applies.

The `Wikipedia rate-limited request=…` warning stays as it is, one per 429 response, so the issue's before and after counts are comparable.

### Settings

`ClientProperties.Wikipedia` gains `rateLimitDelay` (default 1 s) and `rateLimitMaxWait` (default 5 s). `WikipediaRetry` rejects a delay no longer than the longest 5xx back-off (500 ms) at startup. Both settings are both set in `application.yml` beside the other client settings, so a partial override still merges (learnings, #48). The default `user-agent` becomes `AgentLabResearchBot/0.1 (https://github.com/Puneethkumarck/agentlab)`, still overridable with `WIKIPEDIA_USER_AGENT`.

### Tests

The Wikipedia adapter integration test no longer overrides `user-agent`, so a request-shape test checks the `application.yml` default. Backoff tests start the call asynchronously and use Awaitility: `await().during(wait - 100 ms)` asserts that Wikipedia receives only the first request for the whole wait, polling every 10 ms. The tests then check that the call returns the page after the second request. Test settings keep the waits short:
- a 1 s `Retry-After`;
- a 600 ms rate-limit delay;
- a 2 s maximum wait against a 3 s `Retry-After`.

## Risks / Trade-offs

- [Wikipedia rate limits without `Retry-After`, or with waits longer than 5 s] → The fallback backoff (1 s, then 2 s) is still five times the 5xx backoff, and the post-merge eval run records the new warning count on #75. If it does not drop, the next step is client-side throttling (a non-goal here).
- [Timing assertions flake on a slow runner] → The tests assert lower bounds only: no second request within the wait, less a 100 ms margin for polling. A slow machine only delays the second request further.
- [Departure from the `@Retryable` standard is flagged in review] → This design records the reason. Other adapters keep the annotation.
