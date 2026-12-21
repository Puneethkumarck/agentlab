## Why

The chain writes every story with one prompt, so nothing shows whether a writer made for one kind of news writes better, or what it costs. This change adds the route variant, where code sends each story to the writer of its category (#99).

## What Changes

- The **route** variant: `select` and `group` as in the chain, with the same prompts, then one call per story to the writer of the story's category: `write-regulation`, `write-market`, `write-technology` or `write-business`.
- Every finished writer call is checkpointed, so a resumed run asks only for the stories not written yet.
- The recorder records the five fixture-day scenarios for the route. The owner records after the hand-off; the tests that replay the recordings follow.
- The fixture-day eval's row for the route.

Not in this change: parallel writer calls (#100 brings the concurrency cap), any change to the chain's or the baseline's requests, and tuning (#103).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-rules`: the route's stages and their checks, the exact count, the shared rules.
- `newsdesk-digest-api`: "not found", "invalid answer" and resume in a route run.
- `newsdesk-recorded-replies`: the route's scenarios and expected stage calls.

## Impact

- `agents/newsdesk`: `Variant`, one stage contract in `domain.digest`, `RouteWorkflow`, the chain's first two stages moved to a class both variants use, `DigestPrompts`, configuration, prompts, the recorder, README, ERRORS, CONTEXT, THREAT-MODEL and the variants picture. No platform change.
- The chain's and the baseline's requests do not change, so their recordings stay valid.
- One paid eval run, under $3.
