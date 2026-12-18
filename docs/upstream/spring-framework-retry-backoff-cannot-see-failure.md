# Spring Framework core retry: the back-off cannot depend on the failure, so `Retry-After` cannot be honoured

## Summary

`RetryTemplate` and `@Retryable` (Spring Framework 7.1 core retry) pick each delay from a `BackOffExecution`, whose `nextBackOff()` takes no argument and never sees the exception that failed. A client therefore cannot wait for what an HTTP 429 or 503 asks in its `Retry-After` header, or back off longer after a 429 than after a 5xx, with the annotation or a shared `RetryPolicy`. Public APIs ask clients to follow such delays, and a client that cannot follow them keeps getting rate-limited.

## Versions

| Component | Version |
|---|---|
| Spring Framework (`spring-core`, `spring-context`) | 7.1.0 |
| Spring Boot | 4.2.0 |
| Java | 25 |
| Call path | blocking: `RetryTemplate.invoke(Supplier)`, and `@Retryable` through `RetryAnnotationBeanPostProcessor` |

## What the input is

An HTTP response such as `429 Too Many Requests` with `Retry-After: 3`, or `Retry-After: Wed, 21 Oct 2026 07:28:00 GMT` (RFC 9110, section 10.2.3: "the minimum time that the user agent is asked to wait before issuing the redirected request", and for 429 and 503 the same wait before a retry). Wikimedia's API usage guidelines require clients to "follow all instructions to delay or reduce the rate of further requests".

## What the library does with it

From the 7.1.0 bytecode of `RetryTemplate.execute(Retryable)`:

1. The policy's back-off is started once per execution: `RetryPolicy.getBackOff().start()`.
2. After each failure it calls `RetryPolicy.shouldRetry(Throwable)` with the exception.
3. It then calls `BackOffExecution.nextBackOff()`, which takes no arguments, and `Thread.sleep`s for the result.

`RetryState` holds the exceptions, but only `RetryListener` callbacks receive it, and a listener cannot change the sleep. `@Retryable` exposes `delay`, `multiplier`, `maxDelay` and `jitter` as constants, plus a `MethodRetryPredicate` that decides whether to retry, not how long to wait.

| | Expected | Actual |
|---|---|---|
| 429 with `Retry-After: 3` | next attempt after at least 3 s | next attempt after the fixed back-off (for example 200 ms) |
| 429 without the header, after a 5xx-tuned back-off | a longer back-off than a 5xx | the same back-off as a 5xx |

## How to reproduce

```java
var policy = RetryPolicy.builder()
    .includes(RateLimitedException.class)
    .maxRetries(2)
    .delay(Duration.ofMillis(200))
    .build();
new RetryTemplate(policy).invoke(() -> client.get()); // stub: 429 with Retry-After: 3, then 200
```

The second request arrives about 200 ms after the first. No `BackOff` implementation can read the 3 s from the exception, because `nextBackOff()` does not receive it.

## Impact

An application cannot follow a server's `Retry-After` with the framework's own retry support. It either retries too early, collecting more 429s, or writes its own retry around or inside the framework's, which risks multiplying attempts past its bound.

## Suggested fix

Pass the failure to the back-off, for example a default method `long nextBackOff(Throwable lastFailure)` on `BackOffExecution` (or `nextBackOff(RetryState)`) that `RetryTemplate` calls in place of `nextBackOff()`, and an `@Retryable` attribute naming a bean or class that computes the delay from the exception. A built-in `Retry-After` aware back-off for `RestClient`'s `HttpStatusCodeException` would cover the common case.

## Workaround in use

`agents/research/.../infrastructure/client/wikipedia/WikipediaRetry.java` builds a new `RetryTemplate` per call, around a `RetryPolicy` instance whose `shouldRetry` records the failure. Its `BackOffExecution` reads that record: the parsed `Retry-After`, a rate-limit delay (doubling, capped), or the 5xx back-off. This relies on `shouldRetry` running just before `nextBackOff()` on the same thread. The policy is per call because it holds state. Rejected alternatives:

- sleeping in the adapter before throwing, which also sleeps after the last attempt;
- an inner 429 loop under `@Retryable`, which multiplies attempts;
- a `ThreadLocal` hint read by a shared back-off.

Tests: `WikipediaAdapterIntegrationTest` (WireMock: `Retry-After` in seconds and as an HTTP-date, absent, unusable, over the maximum; mixed 429/503 sequences) and `WikipediaRetryTest`. ADR-0001 records the departure from the annotation.

## Not covered

The workaround depends on the call order `shouldRetry` then `nextBackOff`, which is an implementation detail of `RetryTemplate`, not a documented contract. The reactive path (`@Retryable` on a `Mono` or `Flux`) was not checked. Our own parsing treats a past or unparsable `Retry-After` as absent; that choice is ours, not the library's.
