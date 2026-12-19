## Why

Screening can say "offer" when a message may be a question, and today that ends in silence. People should decide whether the agent looks it up (#150, spec #131).

## What Changes

- A message screened as "offer" gets 👀 and no text.
- When anyone but the agent adds 👀 to that message within 24 hours, the agent reads the message again from Slack and answers it in the thread, once.
- The line on joining a channel says what the 👀 means (the owner asked for it on 2026-12-19).
- The app needs the scope `reactions:read` and the event `reaction_added`. The app of #140 has both.

Not in this change: offers that survive a restart and events sent twice (#152), feedback with 👍 and 👎 (#153), how often the agent offers (#151).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-screening`: the decision "offer" leads to a 👀 that people can accept.

## Impact

- `agents/repodesk` only: listener, message handler, a handler and a port for offers, two calls in the Slack adapter, one setting, README, threat model, error codes. `platform-core` does not change.
