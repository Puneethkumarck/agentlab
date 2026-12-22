# Proposal

## Why

The questions the assistant is graded on must exist before its prompt does, or they get written to fit it. Search can already be measured without a model, so its gaps can be known before the graph (#248, #249) and the reranker (#253) are built to close them (issue #245, spec #241).

## What Changes

- At least 18 questions about MiCA in the platform's eval form, with a key beside them: for each question the provisions its answer must cite, each with a short quote, and whether the question decides the comparison of the variants.
- A unit test that fails when a listed provision does not exist or does not hold its quote.
- A free Gradle task, `:agents:regulation:retrievalReport`, that searches with each question and writes a committed report: how many of the listed provisions are among the first 5 and 20 results, for the merged list, for meaning alone and for words alone.

Out of scope: any model call, graders of answers and the paid eval (#247), references (#248), changes to search itself.

## Capabilities

### New Capabilities
- `regulation-evals`: the graded questions, what their answers must cite, and how well search finds it.

### Modified Capabilities

None.

## Impact

- `agents/regulation`: `evals/`, helpers in the test fixtures, an `eval` source set that the fast gate compiles, one Gradle task. The agent itself does not change.
- `platform-eval` is used as it is.
