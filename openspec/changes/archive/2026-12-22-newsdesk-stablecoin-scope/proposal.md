## Why

On the development day the six variants and the owner's labels disagreed on what the digest is for. The owner settled it on 2026-12-22: it is a stablecoin digest, and news with no relation to stablecoins stays out. Today's rule lets all payments news in, so tuning (#103) would optimise for the wrong thing.

## What Changes

- **BREAKING**: the relevance rule has three areas instead of four. General payments news is out. Agentic payments count only when made with stablecoins or tokenised money. News that changes a network where stablecoins or tokenised assets settle is in.
- Every system prompt describes a digest of stablecoin news; the ranking rule orders for a reader who works with stablecoins.
- The fixture days are relabelled, and items are reworded in place where a day would lose its purpose.
- The glossary, README, drawings and context map follow.
- The topic value `PAYMENTS` stays readable until #103 brings new recordings; no prompt names it any more.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-rules`: the relevance rule's areas, and what is out of scope.
- `newsdesk-news-day`: the fixture days hold general payments news that is out of scope.

## Impact

`agents/newsdesk`: prompts (new versions of the relevance rule, the ranking rule and ten system prompts), `application.yml`, fixture days and their labels, tests that name prompt versions, docs. Digests stored under the old prompts are keyed by prompt version and are not returned. The recorded replies were made with the old rule; they still replay. A paid fixture-day eval of the six variants, under $1 each.
