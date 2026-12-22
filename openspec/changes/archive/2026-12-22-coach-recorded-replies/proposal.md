# Study coach: recorded replies

## Why

The coach's business tests replay model replies that were written by hand. The testing standard (AG-X6) asks for replies of the real model on the normal paths. Recording them costs money and needs the owner's approval on #279, so everything around that one run has to be ready first.

## What Changes

- `./gradlew :agents:coach:recordModelReplies` plays six scenarios over the made-up kite course with the real model and saves its replies: a turn that reads a concept, a remembered fact with its check, a compaction, an episode, a graded answer and poisoned material.
- A run that misses its outcome saves nothing, so the earlier recording stays, and the task fails.
- A business test replays the six recordings, and fails when one is missing or came from another model than the pinned one.
- Stop and fault paths stay scripted.

## Capabilities

### New Capabilities

- `coach-recorded-replies`: the recording task, what counts as a good recording, and the replay.

## Impact

`agents/coach` only: test fixtures, tests, the `eval` source set, `build.gradle` and the README, and a sentence in `docs/agents/harness.md`. Nothing the agent runs changes.
