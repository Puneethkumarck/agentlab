## Why

Japan's Payment Services Act is held and the prompt has a new version, but no question has been asked since. Nobody knows whether Japan's act is answered well, or whether the 49 earlier questions still pass (#387).

## What Changes

- A free command, `reportRuns`, sets saved runs from before a change beside saved runs from after it, question by question, with the cost of each run.
- The default variant answers all 61 questions in three runs each, for at most $15 in all.
- `evals/with-japan.md` holds the report, and the README its result.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-evals`: the report on repeated runs, and the measurement with Japan's act.

## Impact

Eval fixtures and one eval program of the regulation assistant, `build.gradle`, `evals/with-japan.md`, the README. The agent itself does not change.
