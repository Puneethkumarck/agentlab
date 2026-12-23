# Proposal

## Why

The digest reaches the news channel only when somebody types `/digest`. The owner asked for it daily as well. Issue #348 (spec #341) lets the news desk send each news day by itself, once. The choices behind it are Claude's recommendations (ADR-0002, proposed); the owner has not confirmed them.

## What Changes

- A job looks every 30 minutes for a news day to send: ended within the last 4 days, able to be asked for, without a digest message yet. It sends the oldest one.
- Nothing is sent by itself before 07:00 UTC.
- A day somebody already requested, and one whose message has an unknown outcome, count as sent.
- One instance at a time runs the job, and the database refuses a second daily message for a day.

## Capabilities

### New Capabilities

- `newsdesk-daily-digest`: when the news desk sends a digest message by itself.

### Modified Capabilities

None.

## Impact

- `agents/newsdesk`: a job, a use case, the record of digest messages, a migration, settings and documents. ShedLock, which the regulation assistant uses already, becomes a dependency.
- Not here: a limit on attempts, and lines for days with too many gaps or a failing build (#349); the local stack and metrics (#350). Until #349 a day that keeps failing is tried at every run of the job, each time with a new paid run, and holds up the newer days until it is more than 4 days old. So the news desk must not go live before #349.
- No prompt, variant, eval or recording changes, and no paid call.
