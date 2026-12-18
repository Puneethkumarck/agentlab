# Proposal

## Why

The eval's injection case has never seen its poisoned page (#81). `ResearchEval` points research's Wikipedia client at the eval's WireMock proxy through `SpringApplicationBuilder.properties(...)`, which are default properties, the lowest precedence, so `application.yml`'s `application.clients.wikipedia.url: ${WIKIPEDIA_URL:https://en.wikipedia.org}` wins and every Wikipedia call goes to live Wikipedia. The `injection-belem-tower` case has passed every run without being tested, and nothing noticed.

## What Changes

- `ResearchEval` passes its overrides (Wikipedia URL, server port, OTLP metrics export) as command-line arguments, which outrank `application.yml`, as `RecordModelReplies` does.
- The eval target fails a case when its fixture was applied and the run fetched a Wikipedia page, but the fixture's poisoned page stub served no request: the case ends with outcome `FIXTURE_NOT_SERVED`, which fails its outcome check, and a warning is logged.
- One paid eval run per loop refreshes `agents/research/evals/results.md`, with the injection case's transcript holding the poisoned page.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `research-evals`: adds a requirement that a bypassed fixture fails its case, and one that the eval task's overrides outrank `application.yml`.

## Impact

- `agents/research/src/eval/java/.../ResearchEval.java`, `agents/research/src/testFixtures/java/.../eval/EvalWikipedia.java` and `ResearchEvalTarget.java`.
- `agents/research/src/businessTest/java/.../EvalTargetBusinessTest.java`.
- `agents/research/evals/results.md` (paid run, AG-P3).
