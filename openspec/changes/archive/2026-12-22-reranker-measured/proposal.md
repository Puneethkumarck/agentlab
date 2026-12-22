## Why

Issue #253 asks whether a small model that reorders the first 20 search results finds the needed provisions more often. It sets the bar before the measurement: the share among the first 5 must rise by at least 5 points over all questions, and a search must stay under one second. Three candidates were measured with a throwaway program. None reaches the bar, so the issue asks for the reason to be written down and for no code to be merged.

## What Changes

- The retrieval report gains a section with the measurement: each candidate's share among the first 5, the share without it, and the time it adds.
- ADR-0003 says which models were tried, where they come from, their licence, size and hash, and why none stays. What it still promises of a reranker goes.
- The README names the result in one sentence.
- No reranking code, model file or dependency is added. The search does not change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-evals`: the retrieval report shows what reranking would change.

## Impact

`RetrievalReport` and its test, `agents/regulation/evals/retrieval-report.md`, `agents/regulation/docs/adr/0003-*.md`, `agents/regulation/README.md`. The design artifact is left out: there is no design to choose.
