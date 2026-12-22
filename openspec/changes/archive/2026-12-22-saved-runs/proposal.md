## Why

A run of `langgraph` leaves nothing behind: when it stops partway, its paid model calls are lost, and once it has ended nobody can look at it again. Saving each step (#311, agent ADR-0004) makes a stopped run go on, and is what the later tickets (lease, deletion, looking back, branching) build on.

## What Changes

- Every `langgraph` run is saved after each step in LangGraph4j's Postgres store, together with what the run knows beside its messages: usage, provisions given, texts shown, the repair.
- `POST /v1/questions` takes an optional `savedRunId`. Sent again with the same question, it goes on from the last saved step, or gives the saved outcome of a run that has ended.
- A run stopped by time, a crash or an unavailable model can go on. A model reply that came after the time was up is kept and used then, not paid for twice.
- An unfinished run saved with another model, prompt or corpus starts anew, and its steps are deleted.
- A `savedRunId` is refused as a bad request when it is badly formed, when the variant saves no runs, or when it belongs to another question. #312 gives the last case a code of its own.
- The guard checks the question before the first save.
- The platform's run context can start a tool loop with usage carried over.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-answers`: runs of `langgraph` are saved and go on by their ID.
- `regulation-evals`: eval runs send no ID.
- `run-budget`: a tool loop can go on with what it had used.

## Impact

- `agents/regulation`: API request, engine, one migration (three tables of the library, one of ours), settings, README, `ERRORS.md`. `platform-core`: `RunContext`, `RunAnswer`, additions only.
- New library: `langgraph4j-postgres-saver` 1.9.15 (MIT). It uses the PostgreSQL driver the agent has.
- The answers of the other variants do not change. No paid run.
