## Why

The chain decides what is in scope in one call over the whole day. This change adds the parallel variant, where every item gets three votes of its own, so the comparison shows what many small calls buy and cost (#100).

## What Changes

- The **parallel** variant: three votes per feed item, made at the same time under a cap; items with at least two votes go to the chain's `group` and `write`.
- A failed vote (refused, or invalid after its repair) counts as no. When more than one vote in ten failed, the run ends `INVALID_ANSWER` at stage `vote` (ADR-0003).
- Every vote has its own checkpoint, so a resumed run asks only for the missing ones.
- **Platform:** `StageCaller.vote`, a call whose refusal does not stop the run; a checkpoint names the model that answered its own call. Research and the Slack agent behave as before.
- The recorder records the five fixture-day scenarios for the variant, and the fixture-day eval gets its row.

Not in this change: a cap on the calls of other variants (the workers of #101 use the same one), tuning (#103).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `platform-stage-output`: votes. `run-budget`: a refused vote. `platform-checkpoints`: votes, and the model of a checkpoint made beside other calls.
- `newsdesk-digest-rules`: the variant's stages, the majority, the failure limit, the cap. `newsdesk-digest-api`: its step cap, "not found", resume. `newsdesk-recorded-replies`: its scenarios.

## Impact

- `platform-core`: `StageCaller`, `RunBudgetAdvisor`, `ModelCalls`. `agents/newsdesk`: the variant, a call pool, configuration, prompts, recorder and docs.
- The other variants' requests do not change, so their recordings stay valid.
- One paid eval run under $3, and one recording the owner approved.
