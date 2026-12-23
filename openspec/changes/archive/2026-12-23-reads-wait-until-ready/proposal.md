## Why

A question sent before the laws are stored is told to try again (#337). A search and the list of acts are not: in the same seconds they can return nothing, or what an earlier corpus held, as if that were the answer (#339).

## What Changes

- `POST /v1/searches` and `GET /v1/acts` get the same 503 `AGL-REG-0203` until the agent reports ready.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-corpus`: what is read from the corpus waits until it is stored.
- `regulation-search`: a search is answered once the laws are stored.

## Impact

- `agents/regulation`: the check moves into a class of its own that three handlers share; a handler for searches; README, `ERRORS.md`, ADR-0005.
- No new code, setting, library or migration. No paid run.
