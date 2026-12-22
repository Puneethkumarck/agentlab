# Proposal

## Why

The coach remembers what a learner says about themselves, but not what a session was about, what was hard in it and what should come next (issue #277).

## What Changes

- A closed session with at least one turn of its own gets an episode, written by a model run of its own from messages and replies, without material.
- Opening a session closes the one that is open, instead of being refused. `AGL-COA-0202` goes away.
- An episode that could not be written is tried again when the next session opens.
- The model can recall episodes by meaning and by words. The newest one is in the first turn of every session.

## Capabilities

### New Capabilities
- `coach-episodes`: what is kept of a closed session, and how it is found again.

### Modified Capabilities
- `coach-sessions`: what opening a session does with the open one.

## Impact

- `agents/coach`: one table, one column, one model call, one read-only tool, a local embedding model (about 140 MB more in the image), the prompts.
