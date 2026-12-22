# Comparison of the variants of the regulation assistant

Written by `./gradlew :agents:regulation:compareVariants` from saved runs; do not edit. Three runs of each variant with claude-opus-5-5, on 2026-12-22. A question counts as passed when it passed in at least 2 of the 3 runs. Acts held: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

| Variant | All questions | Deciding questions | Passed in each run | Answers that used the graph | Groundedness (uncalibrated) | Cost per question (USD, without the judge) | Time, median | Tokens, median |
|---|---|---|---|---|---|---|---|---|
| one-search | 19/37 (51%) | 3/11 (27%) | 19, 19, 19 | 0 | 47/57 | 0.0422 | 4.2 s | 7263 |
| search | 37/37 (100%) | 11/11 (100%) | 37, 36, 37 | 0 | 87/102 | 0.0400 | 8.0 s | 12603 |
| graph | 37/37 (100%) | 11/11 (100%) | 37, 37, 36 | 51 | 85/102 | 0.0408 | 8.6 s | 14062 |

## The rule for the default

`graph` passed 11 of the 11 deciding questions and `search` 11. The graph is **not better**, so the owner decides on the default.

## Where the variants differ, or did not always pass

| Question | Deciding | one-search | search | graph | Variants differ | Why it failed |
|---|---|---|---|---|---|---|
| change-of-mind | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| one-of-a-kind | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| small-offer | no | 0/3 | 2/3 | 2/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; search: must cite: mica:4(4); graph: must cite: mica:4(4) |
| emt-significant | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| bank-own-funds | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| dollar-payments | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| emt-cash-in-fee | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; one-search: must cite: mica:49(6), mica:46(1)(a), mica:55 |
| reseller-bonus | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| fixed-costs | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| giveaway-wallet | yes | 0/3 | 3/3 | 3/3 | yes | one-search: must cite: mica:4(3)(a) |
| dollar-coin-licence | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| bankrupt-us-issuer | no | 0/3 | 3/3 | 3/3 | yes | one-search: must cite: genius:11(a)(1) |
| us-government-guarantee | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| interest-eu-and-us | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; one-search: must cite: mica:50(1) |
| backing-eu-and-us | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| redemption-fee-eu-and-us | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| issuers-eu-and-us | yes | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| does-mine-comply | no | 0/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
