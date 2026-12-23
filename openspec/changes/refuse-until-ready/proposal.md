## Why

The HTTP port opens a few seconds before the laws are stored. A question sent in that gap ends in a 500 and an "internal failure" in the log, although nothing is broken (#337). A variant that does not notice the gap could pay for a model call over an empty corpus, or answer from the text of an earlier version.

## What Changes

- A question sent before the agent reports ready is refused with 503, a code of its own, `Retry-After` and a message that says to try again shortly. No run starts, so no model is called and nothing is saved.
- A corpus that is missing after the agent was ready stays an internal error.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-answers`: a question is refused until the agent is ready.

## Impact

- `agents/regulation`: question controller, one exception, one error code, README, `ERRORS.md`.
- No new library, setting or migration. No paid run.
