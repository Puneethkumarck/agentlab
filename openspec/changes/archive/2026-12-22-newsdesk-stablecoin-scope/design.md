## Context

A run's checkpoint and stored digest are keyed by the day, the variant, the model and the versions of the variant's prompts (`RequestKeys`). Business tests replay recorded model replies; only the owner records.

## Goals / Non-Goals

**Goals:** one scope in the rule, prompts, labels and docs; a green gate without new recordings.

**Non-Goals:** borderline examples and budgets (#103); new recordings (#103); the owner's development-day labels.

## Decisions

- **D1 New versions, no edits in place.** Each prompt whose text changes gets a `v2`; the `v1` files stay, as in the other agents. The version is in the key, so an old digest is never returned. No clean-up of the table is needed.
- **D2 `PAYMENTS` stays in `Topic` for now.** Without it 26 replays fail, because the recorded replies hold it. Editing recordings by hand would make them false. The reply schema still allows the value, and the model used it in 7 of 151 stories of the last eval, always beside a current topic. That is accepted until #103: topics are not graded, and each of those stories is in scope. #103 removes it together with the new recordings.
- **D3 Reword in place.** The recordings depend on item counts and numbers, so no item is added, removed or moved, and links stay. Wording changes identically in every capture that holds the item.
- **D4 Which items are reworded.** Where a day would lose its purpose: the payments and agent stories of the busy day (it needs 12 stories in scope), the fine of the near-duplicate day with its follow-up on 2026-03-10, and the agent stories of the other days. Two items are reworded to cover the rule's edges: on 2026-03-24 a settlement network that changes its signatures (in), on 2026-02-10 shopping agents that pay by card (out). The card fees of the ordinary day and the instant payments of the injection day stay as they are and become out of scope.

## Risks / Trade-offs

- [The replayed digests cite items that are now out of scope] → they test the code, not the rule; the pull request says so, and #103 records anew.
- [The model still returns `PAYMENTS`, since the schema allows it] → it does, seldom, and never alone; see D2.
