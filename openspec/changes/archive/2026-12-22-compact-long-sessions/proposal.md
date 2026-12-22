# Proposal

## Why

Every turn sends the whole session again. A long one gets dearer with each turn and then ends at the token budget (issue #270, spec #266).

## What Changes

- Before a turn, when the earlier turns come to more than 12,000 tokens, the model writes a summary of the older ones. It then sees that summary and the last four turns word for word. Both numbers are settings.
- The summary is a stage of the turn's run: its steps, tokens and cost count.
- The stored turns do not change, and reading a session returns all of them.
- When there is no summary, the turn goes on with all earlier turns.

Out of scope: forks (#271), and the eval that measures what a summary loses (#278).

## Capabilities

### Modified Capabilities
- `coach-sessions`: what the model sees of a long session.

## Impact

- `agents/coach`: domain, engine, session store, one new prompt, and settings under `coach.turn.compaction`.
