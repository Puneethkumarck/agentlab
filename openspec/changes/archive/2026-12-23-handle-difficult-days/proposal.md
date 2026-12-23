# Proposal

## Why

The daily message (#348) handles days that go smoothly. A day whose digest keeps failing is tried again every 30 minutes, each time with a new paid run, and holds up the newer days. A day with too many gaps passes in silence. Issue #349 (spec #341) settles both. The choices are Claude's recommendations (ADR-0002, proposed); the owner has not confirmed them.

## What Changes

- Each failed attempt at a news day is counted. After 5, a setting, the job gives the day up and says so in one line.
- A day with too many gaps gets one line, once.
- A corpus that cannot be read holds up nothing and costs no attempt.
- Days that become ready late, partial days, quiet days and a pause of several days get tests of their own.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-daily-digest`: a limit on attempts, and lines for days with too many gaps and for days given up.

## Impact

- `agents/newsdesk`: the daily use case, two more digest messages, a table of attempts, a digest message without a run, a setting and documents.
- No prompt, variant, eval or recording changes, and no paid call.
