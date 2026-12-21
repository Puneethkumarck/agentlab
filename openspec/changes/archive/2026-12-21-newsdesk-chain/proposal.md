## Why

The baseline builds the digest in one call, so nothing shows whether splitting the work pays off. This change adds the first workflow of several stages, the chain, and makes it the variant a request gets when it names none (#97).

## What Changes

- The **chain** variant: `select` the in-scope items, `group` them into stories in ranking order, `write` the first 10. Each stage is one `StageCaller` call, checked by code and repaired once.
- **BREAKING:** a request that names no variant gets the chain instead of the baseline.
- The count of stories not shown is exact for the chain, since code counts the grouped stories.
- **Platform:** a stage's chat span carries its call's cost beside its tokens.
- The recorder records each variant's scenarios: the five fixture days for the chain beside the baseline's, with a check that near-duplicates become one story. The owner records after the hand-off; the tests that replay the recordings follow.
- The fixture-day eval's row for the chain.

Not in this change: checkpoints and resume (#98), the other variants.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-api`: the chain is the default variant; "not found" and "invalid answer" in a run of several stages.
- `newsdesk-digest-rules`: the chain's stages and their checks, the exact count, which stages hold the shared rules.
- `newsdesk-recorded-replies`: scenarios per variant, the expected stage calls, the near-duplicates check.
- `run-observability`: the cost of a stage's call on its chat span.

## Impact

- `platform-core`: `telemetry` (`StageObservationFilter`). Agent 1's spans stay as they are.
- `agents/newsdesk`: `Variant`, three stage contracts in `domain.digest`, `ChainWorkflow`, `DigestPrompts`, configuration, prompts, the recorder, README, ERRORS, CONTEXT, THREAT-MODEL. The baseline's requests do not change, so its recordings stay valid.
- One paid eval run, under $3.
