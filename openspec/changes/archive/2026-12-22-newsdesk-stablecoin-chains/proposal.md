## Why

Labelling the first eval days (#104), the owner drew two lines differently from the relevance rule: upgrades of chains that carry a lot of stablecoins are news for this digest, and so are software agents that handle money, with or without a stablecoin. The variants would be graded against labels their rule contradicts (#260).

## What Changes

- **BREAKING**: `relevance-rule` `v4` lets in upgrades of chains that carry a lot of stablecoins, and agents that pay or handle money, also by card. This reverses part of #239.
- Out stay upgrades of other chains, hacks that name no stablecoin, and agents that only help people shop.
- The fixture days get one item in and one out for each line.
- The recorded model replies are made again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-rules`: what the relevance rule lets in.

## Impact

`agents/newsdesk`: the relevance rule, `application.yml`, fixture days and labels, tests that name the version, docs, recordings. Digests stored under `v3` are not returned. Paid runs: at most $5 for the evals, and one recording with the owner's approval. No eval day is run.
