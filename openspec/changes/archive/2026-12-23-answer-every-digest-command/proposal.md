# Proposal

## Why

`/digest` needs a date, and a reader rarely knows which news day is ready. A day without news is told to one person only, a partial day looks like a whole one, and nothing limits the requests. Issue #347 (spec #341) closes these gaps. The choices behind it are Claude's recommendations (ADR-0002, proposed); the owner has not confirmed them.

## What Changes

- `/digest` without a date takes the newest ended news day of the last 4 that can be asked for.
- A digest message names the feeds with a gap.
- A day without news in scope is posted as one line for everyone.
- Every other ending gets a private reply of its own that says what to do next.
- At most 20 requests per UTC day are taken, counted in the database.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-messages`: the command without a date, the endings, gaps in a message and the daily limit.

## Impact

- `agents/newsdesk`: the command's listener and handler, the message and its layout, a counter with a migration, settings and documents.
- `platform-test`: the clock a test can move, until now one copy in each of two agents.
- Not here: the daily message (#348, #349), the local stack and metrics (#350).
- No prompt, variant, eval or recording changes, and no paid call.
