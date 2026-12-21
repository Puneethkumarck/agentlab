## 1. Platform

- [x] 1.1 `StageObservationFilter` adds `agentlab.call.cost_usd` to a stage's chat span, by the model that answered; unit tests for a priced, an unpriced and a non-stage call

## 2. Domain

- [x] 2.1 `Selection`, `StoryGroup`, `Grouping`, `StoryText`, `Writing` with their `problems`, transition conditions and the join to `DraftDigest`; a unit test for every rule
- [x] 2.2 `Variant.CHAIN` as the default

## 3. Engine

- [x] 3.1 The chain's prompts and their rendering; unit tests for the shared rules, the fences and the versions
- [x] 3.2 Stage replies, mappers, `ChainWorkflow`, limits in `application.yml`; unit tests for each way a run ends

## 4. Scripted business tests

- [x] 4.1 Baseline tests name their variant; chain tests: default, stages and inputs, repair and invalid per stage, nothing selected, near-duplicates, exact count, step cap, budget, fencing, request shape, trace with tokens and cost per stage

## 5. Documentation

- [x] 5.1 README, ERRORS, CONTEXT, THREAT-MODEL

## 6. Eval and recorder, up to the hand-off

- [x] 6.1 Scenarios per variant, the stage check and the near-duplicates check, with unit tests
- [x] 6.2 Paid fixture-day eval for the chain (cap $3); its row and its README lines
- [x] 6.3 Hand off to the owner for the recording

## 7. After the recordings are committed

- [x] 7.1 Business tests replay the five chain recordings; `RecordingsTest` again requires one file per scenario
- [x] 7.2 What the recording showed, in the README
