## Why

The word search finds 1 of the 38 provisions the eval's answers must cite among its first 5, and pulls the merged list below the search by meaning alone (9 against 17). `ts_rank_cd` counts how often any searched word occurs, so a long provision that repeats "tokens" beats the short one that answers the question (#261).

## What Changes

- The word ranking becomes BM25, written in SQL inside the same statement. A repeated word counts less each time, a rare word more than a common one, and a long provision less than a short one with the same words.
- The merge stays as it is: 20 by meaning, 20 by words, reciprocal rank with k = 60.
- The retrieval report is written again, and ADR-0003 says what was chosen and why.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-search`: how provisions are ranked by words.

## Impact

- `ProvisionSearchAdapter`: the SQL. No migration, no new dependency, no change to the endpoint or the corpus hash.
- A search of MiCA takes about 30 ms instead of 14.
- `evals/retrieval-report.md`, `README.md` and ADR-0003 of the regulation agent. No question or label changes.
