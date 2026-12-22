## Why

A saved run shows how an answer came about, but not how it depends on what a lookup returned (#315). The owner wants to change one result and see what the model does then.

## What Changes

- `savedRuns` gets a third use, `branch <id> <step>`: a new run goes on from that step of a saved one, as it was or with one lookup result replaced by the text of a file.
- The branch is a saved run of its own that names where it came from. The original stays as it was.
- Branching calls the paid model. The command says so and refuses without a key. `AGENTS.md` names it as the third use of the key, run only by the owner.
- The HTTP API does not serve a branch: its ID is refused there.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-saved-runs`: branching from a step.
- `regulation-answers`: the ID of a branch is refused.

## Impact

- `agents/regulation`: migration V9 (two columns), the engine of `langgraph`, a handler, the command, README, `ERRORS.md`.
- `AGENTS.md`, `docs/agents/harness.md`.
- No new library. No paid run is made for this change.
