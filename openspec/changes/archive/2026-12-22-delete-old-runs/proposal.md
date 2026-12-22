## Why

Saved runs hold what people asked, and nothing deletes them yet (#313).

## What Changes

- The agent deletes saved runs that began more than 30 days ago, with all their steps: when it starts and once a day.
- `regulation.saved-runs.keep-days` changes the number of days. A value outside 1 to 3,650 stops the start.
- A run that is still going is never deleted.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-answers`: saved runs are deleted after a set time.

## Impact

- `agents/regulation`: a scheduled job, one setting, migration V7 (ShedLock's table), README.
- New library: ShedLock 7.13.0 (Apache 2.0), which the standards name for scheduled jobs. The first scheduled job in this repo.
- No paid run.
