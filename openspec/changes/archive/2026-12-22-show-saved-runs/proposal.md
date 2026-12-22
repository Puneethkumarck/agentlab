## Why

`langgraph` saves each step of its runs, but nothing shows them (#314). The owner wants to see how a run came to its answer.

## What Changes

- A local command, `./gradlew :agents:regulation:savedRuns`, lists the saved runs and shows one step by step, on the screen or in a file.
- It reads the database only. It starts no agent, needs no key and calls no model.
- A saved run keeps the text of its question and the acts it named. Until now the table held only a hash of them.

## Capabilities

### New Capabilities
- `regulation-saved-runs`: looking back at saved runs with a local command.

### Modified Capabilities

None.

## Impact

- `agents/regulation`: migration V8 (two columns), the repository, a command with its Gradle task, README.
- No new library. No paid run.
