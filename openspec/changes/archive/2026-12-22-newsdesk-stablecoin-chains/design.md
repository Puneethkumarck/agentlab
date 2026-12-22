## Context

Every prompt that decides scope embeds the relevance rule, so one new version changes all six variants.

## Goals / Non-Goals

**Goals:** the rule says what the owner's labels say; the fixture days test both lines.

**Non-Goals:** tuning on an eval day; a new topic or category; a change to the owner's sheets.

## Decisions

**D1. The rule names the chains the owner named.** Ethereum, Solana and the XRP Ledger count; Bitcoin and Hyperliquid do not. For any other chain the model goes by the item and its own knowledge. The list is the owner's decision; no other chain from an eval day is added to it, since that would copy the answers into the prompt.

**D2. No new example.** The two lines are stated as clauses. An example would have to come from an eval day.

**D3. The fixture items are invented and unlike the rule's examples.** Their teasers say how many stablecoins the chain carries, since an invented chain cannot be known.

**D4. Sheet of 2026-12-19:** no item there is decided differently by the new lines, so none is listed for the owner.

## Risks / Trade-offs

- The lines were drawn on eval days, so two of the seven days informed the rule's scope. It is the definition of the task, not a fit to the variants' mistakes: no variant has run on those days.
- "A lot of stablecoins" is a judgement for chains the rule does not name, and variants may differ on it.
