## 1. Platform

- [ ] 1.1 `StageObservationFilter` adds `agentlab.call.cost_usd` to a stage's chat span, by the model that answered; unit tests for a priced, an unpriced and a non-stage call

## 2. Domain

- [ ] 2.1 `Selection`, `StoryGroup`, `Grouping`, `StoryText`, `Writing` with their `problems`, transition conditions and the join to `DraftDigest`; a unit test for every rule
- [ ] 2.2 `Variant.CHAIN` as the default

## 3. Engine

- [ ] 3.1 The chain's prompts and their rendering; unit tests for the shared rules, the fences and the versions
- [ ] 3.2 Stage replies, mappers, `ChainWorkflow`, limits in `application.yml`; unit tests for each way a run ends

## 4. Scripted business tests

- [ ] 4.1 Baseline tests name their variant; chain tests: default, stages and inputs, repair and invalid per stage, nothing selected, near-duplicates, exact count, step cap, budget, fencing, request shape, trace with tokens and cost per stage

## 5. Documentation

- [ ] 5.1 README, ERRORS, CONTEXT, THREAT-MODEL

## 6. Eval and recorder, up to the hand-off

- [ ] 6.1 Scenarios per variant, the stage check and the near-duplicates check, with unit tests
- [ ] 6.2 Paid fixture-day eval for the chain (cap $3); its row and its README lines
- [ ] 6.3 Hand off to the owner for the recording

## 7. After the recordings are committed

- [ ] 7.1 Business tests replay the five chain recordings; `RecordingsTest` again requires one file per scenario
- [ ] 7.2 What the recording showed, in the README
