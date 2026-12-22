# Proposal

## Why

The coach forgets the learner when a session closes. It should know next week that they study in the evenings and like code first (issue #272, spec #266).

## What Changes

- The model can propose memories with its reply: a fact about the learner or a preference, with the learner's own words that support it. Code decides which are stored.
- The current memories go into every turn as data.
- The reply says what was remembered and what was not, and why.
- A learner can list their memories, delete one, and delete everything the coach holds about them.

Out of scope: the second model check (#273), and episodes (#277).

## Capabilities

### New Capabilities
- `coach-memory`: what the coach remembers of a learner, and how it gets there.

## Impact

- `agents/coach`: new domain package, table, endpoints and prompt parts.
- `platform-core`: an audit event for a refused memory, and an option of the guard advisor for fields of the final answer that the agent checks itself.
