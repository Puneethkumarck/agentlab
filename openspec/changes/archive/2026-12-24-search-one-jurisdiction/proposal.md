## Why

A question that names no jurisdiction should be answered for each one whose acts answer it. The search ranks all acts together, so one act can fill the results, and the answer leaves out another jurisdiction without saying so: `giveaway-wallet` gave Japan's rule in one of three answers (#402). Dubai and Abu Dhabi will make this more likely.

## What Changes

- `search_provisions` takes an optional jurisdiction and then finds only provisions of its acts.
- The prompts of `graph` (and so `langgraph`) and `search` ask for one search in each jurisdiction when the question points to none. They get new versions.
- The report on repeated runs also shows the acts cited before a change.
- The 23 questions that name no jurisdiction are asked three times, for at most $5.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-answers`: the search tool, the limit to acts, the rule on jurisdictions.
- `regulation-evals`: the report's table, and the measurement.

## Impact

The model's lookups, two prompt files and the setting that names them, the report, the README. The HTTP API, the SQL of the search and `one-search` do not change. A stopped `langgraph` run from before starts anew, because its prompt has changed.
