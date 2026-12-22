## Why

The relevance rule, the token budgets, the timeouts and the editor's pass mark were guessed before any variant had read real news. The owner has now labelled the development day (#95), so they can be set from measured runs (#103, spec #86).

## What Changes

- The news desk's eval runs on a second dataset, the development day, read from the private corpus, with a results file of its own.
- The relevance rule gets borderline examples from the owner's labels, paraphrased, as version `v3` (`v2` is the narrower scope of #239). Every variant keeps using the same text.
- Token budgets, timeouts, the concurrency cap and the editor's pass mark are set from what the runs used.
- The fixture-day eval is run again for all six variants, and the model replies that business tests replay are recorded again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-evals`: a dataset of captured days.
- `newsdesk-digest-rules`: borderline examples in the relevance rule.
- `newsdesk-digest-api`: a stored result that can no longer be read counts as none.

## Impact

- `agents/newsdesk`: the eval program, `evals/`, the `relevance-rule` prompt, `application.yml`, the README, recordings.
- Paid runs under #103's caps: $25 in total, $3 for each eval run, at most 3 rounds.
- No publishers' text enters this repository, a pull request or an issue (news desk ADR-0001).
