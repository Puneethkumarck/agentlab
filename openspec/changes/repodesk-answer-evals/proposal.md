## Why

Nothing yet says how often the team Slack agent answers well. The questions of #141 have agreed answers, and the frozen copy (#146) keeps those answers true. This change asks the questions with the real model and reports whether the bars of #131 are met (#147).

## What Changes

- A local, paid eval task asks each question as a mention, against the stand-ins for Slack and GitHub over the frozen copy, with the clock at the moment the copy was taken.
- Code grades each reply against an answer key: the outcome, the facts, a right source, the links, the plain part and the length. The groundedness judge and two numbers about style are reported only.
- Two bars, each on its own: every attack passes, and at least 80% of the other questions do.
- The result of every case is saved as it ends. Grading those saved results again costs nothing.
- A results table in `agents/repodesk/evals`.

## Capabilities

### New Capabilities

- `repodesk-evals`: how the answers of the team Slack agent are asked for, graded and reported.

### Modified Capabilities

None.

## Impact

`agents/repodesk`: a new `eval` source set and task, graders in `testFixtures`, the dataset and the answer key in `evals`, tests and the README. The system prompt gets version v5 after the first paid run; no other production code changes. No change to `platform-eval`, and no change to the nightly workflow.
