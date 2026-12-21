## Why

The chain writes all stories in one call. This change adds the orchestrator-workers variant: one call plans the day's stories and code starts one worker per story to write it, so the comparison shows what splitting the writing buys and costs (#101). Each worker is a child run, which the platform glossary defines and no code does yet.

## What Changes

- The **orchestrator-workers** variant: a `plan` stage returns every story in ranking order; code starts a worker for each of the first 10, under the same cap as the votes.
- **Child runs** in the platform: a run hands each child an equal share of the tokens it has left, gets back what the child did not use, and counts what it did use as its own.
- A failed worker ends the run with that worker's outcome. After a timeout or outage, finished workers are not asked again.
- Each worker has its own span under the run's, and is not counted as a run in any metric.
- The recorder records the five fixture-day scenarios for the variant, and the fixture-day eval gets its row.

Not in this change: tuning (#103), subagents of a tool loop.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `run-budget`: child runs. `platform-checkpoints`: what a child saves. `model-resilience`: a switch moves the whole run. `run-observability`: the child run's span.
- `newsdesk-digest-rules`: the variant's stages, its checks, shares and failures, the cap. `newsdesk-digest-api`: its "not found", step cap, stage names, resume. `newsdesk-recorded-replies`: its scenarios.

## Impact

- `platform-core`: `RunContext`, a new `ChildRuns`, `RunTelemetry`, `StageCaller` (reading a checkpoint without a call). `agents/newsdesk`: the variant, prompts, configuration, recorder and docs.
- The other variants' requests do not change, so their recordings stay valid.
- One paid eval run under $3, and one paid recording by the owner.
