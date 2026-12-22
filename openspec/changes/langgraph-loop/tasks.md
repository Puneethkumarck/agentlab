## 1. Architecture rule

- [x] 1.1 Failing test with a fixture class, then the shared rule: no LangGraph4j in domain or application

## 2. The engine

- [x] 2.1 Test, then code: the serializer keeps every part of an assistant message, and the copy equals the original
- [x] 2.2 Tests, then code: setting `langgraph`, with the prompt and tools of `graph`
- [x] 2.3 Business test, then code: the same requests as `graph`, for replies with reasoning, two lookups at once, a repair, a reminder and the fallback model
- [x] 2.4 The business tests of `graph` (answers, lookups, limits, timeout, model calls, poisoned provision, recorded replies) run on `langgraph`
- [x] 2.5 Tests, then code: a run longer than the library's step limit; spans of the steps under the run's span

## 3. The eval

- [x] 3.1 Tests, then code: `langgraph` as an eval variant with the path rules of `graph`; the comparison refuses its runs

## 4. Documents

- [x] 4.1 README (settings, variants), the comment in `application.yml`, and any other place that lists the variants
