# Proposal

## Why

`graph` and `search` both pass all 37 questions, so nobody can tell whether following the law's own references is worth anything. The questions are too easy to show a difference (#316, parent #309).

## What Changes

- Twelve new questions: six whose answer lies two or more references away, three on dates, three where a similar rule is the wrong answer.
- The key names the path of references for each of the six, and the similar provision for each of the three near-misses.
- Tests check that each link of a path exists in the corpus and that an answer resting on the similar provision fails.
- The six are marked as deciding, before any search or variant has seen them.

No variant and no search runs on them in this change. The pull request waits for the owner, who checks the questions and their key.

## Capabilities

### Modified Capabilities

- `regulation-evals`: harder questions, and what the key says about them

## Impact

- `evals/questions.yaml`, `evals/must-cite.yaml`, the key's reader and its tests, README.
- A run of the eval asks 49 questions instead of 37. Saved runs over 37 questions can no longer be compared with the free task; the committed comparison stays.
- `evals/retrieval-report.md` and `evals/results.md` stay as they are until #317 runs.
