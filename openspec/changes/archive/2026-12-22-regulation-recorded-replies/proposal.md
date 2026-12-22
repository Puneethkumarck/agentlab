## Why

The regulation agent's business tests answer with model replies written by hand. They cannot show that the agent still works with what the real model sends. The other three agents already replay recorded replies (AG-X6); this one does not (#254).

## What Changes

- A key-gated task `:agents:regulation:recordModelReplies` records seven scenarios with the real model: a direct answer, a followed reference, a defined term, not found and a poisoned provision with the `graph` variant, and a direct answer with `search` and with `one-search`.
- A run that misses its outcome, its citation or its tool path is not recorded: the earlier file stays and the task fails.
- Business tests replay every committed recording through the whole agent, and hand-written replies of the same scenarios, so the replay is tested before anything is recorded.
- A second made-up act, with one provision that holds an injected instruction, in a corpus folder of its own.
- The README and `docs/agents/harness.md` name the task.

## Capabilities

### New Capabilities
- `regulation-recorded-replies`: how the regulation agent's model replies are recorded, checked and replayed.

### Modified Capabilities

None.

## Impact

- `agents/regulation`: test fixtures, business tests, the `eval` source set, `build.gradle`, README, THREAT-MODEL. No production code.
- One paid recording, under $1, which the owner approves first.
