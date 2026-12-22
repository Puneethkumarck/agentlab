## Why

Nothing stops two requests with one `savedRunId` from running at the same time (#312). LangGraph4j then mixes the steps of both in one history, and the model is paid twice.

## What Changes

- A run holds its ID by a lease in `saved_run`. A second request for an ID whose run is still going is refused with a code of its own, also on another instance of the agent.
- The lease is renewed with each saved step, in the same transaction. A run that lost its lease saves nothing more.
- A run that ends or stops frees its ID at once. After a crash the ID frees itself when the lease runs out.
- **BREAKING** An ID that belongs to another question, or to other acts, gets 409 and a code of its own. It was 400 `AGL-REG-0003`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-answers`: one run at a time for each ID, and two new error codes.

## Impact

- `agents/regulation`: migration V6 (two columns), repository, engine, handler, error codes, one setting, README, `ERRORS.md`.
- No new library. No paid run.
