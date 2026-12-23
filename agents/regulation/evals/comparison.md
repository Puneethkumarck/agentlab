# Comparison of the variants of the regulation assistant

Written by `./gradlew :agents:regulation:compareVariants` from saved runs; do not edit. Each variant was asked each question in three runs with claude-opus-5-5, on 2026-12-22, 2026-12-23; the first and the harder questions in runs of their own. A question counts as passed when it passed in at least 2 of its 3 runs. Acts held: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

## All 49 questions

| Variant | Questions | Deciding questions | Answers that used the graph | Groundedness (uncalibrated) | Cost per question (USD, without the judge) | Time, median | Tokens, median |
|---|---|---|---|---|---|---|---|
| one-search | 25/49 (51%) | 5/17 (29%) | 0 | 61/79 | 0.0428 | 4.4 s | 7510 |
| search | 49/49 (100%) | 17/17 (100%) | 0 | 114/138 | 0.0422 | 8.3 s | 12617 |
| graph | 49/49 (100%) | 17/17 (100%) | 61 | 115/138 | 0.0438 | 9.2 s | 14488 |
| langgraph | 49/49 (100%) | 17/17 (100%) | 69 | 109/138 | 0.0452 | 10.7 s | 14653 |

## The first 37 questions

| Variant | Questions | Deciding questions | Passed in each run | Answers that used the graph | Groundedness (uncalibrated) | Cost per question (USD, without the judge) | Time, median | Tokens, median |
|---|---|---|---|---|---|---|---|---|
| one-search | 19/37 (51%) | 3/11 (27%) | 19, 19, 19 | 0 | 47/57 | 0.0422 | 4.2 s | 7263 |
| search | 37/37 (100%) | 11/11 (100%) | 37, 36, 37 | 0 | 87/102 | 0.0400 | 8.0 s | 12603 |
| graph | 37/37 (100%) | 11/11 (100%) | 37, 37, 36 | 51 | 85/102 | 0.0408 | 8.6 s | 14062 |
| langgraph | 37/37 (100%) | 11/11 (100%) | 37, 37, 37 | 59 | 84/102 | 0.0429 | 10.3 s | 14417 |

## The 12 harder questions

| Variant | Questions | Deciding questions | Passed in each run | Answers that used the graph | Groundedness (uncalibrated) | Cost per question (USD, without the judge) | Time, median | Tokens, median |
|---|---|---|---|---|---|---|---|---|
| one-search | 6/12 (50%) | 2/6 (33%) | 6, 6, 6 | 0 | 14/22 | 0.0448 | 5.5 s | 7703 |
| search | 12/12 (100%) | 6/6 (100%) | 12, 12, 12 | 0 | 27/36 | 0.0489 | 11.3 s | 13207 |
| graph | 12/12 (100%) | 6/6 (100%) | 12, 12, 12 | 10 | 30/36 | 0.0532 | 11.6 s | 15341 |
| langgraph | 12/12 (100%) | 6/6 (100%) | 12, 12, 12 | 10 | 25/36 | 0.0524 | 11.9 s | 15071 |

## The rules of ADR-0004

- `langgraph` passed 49 of the 49 questions and `graph` 49. It passed every deciding question that `graph` passed. So it **counts as equal** to `graph`. It does not become the default either way.
- On the harder deciding questions `graph` passed 6 of the 6 and `search` 6. That is a tie, so **nothing changes**: `graph` stays the default.

## The code of the two loops

Lines of the main code and the migrations that only one of the two variants needs, without blank lines, `package` and `import`. Left out is every class that both use: the tools, the prompts, the class that builds the requests of both loops, and the classes that got a few methods more so that a run can go on. So the lines of `langgraph` are a lower bound. The loop of `graph` is short because Spring AI brings most of it. The loop of `langgraph` also holds the few steps that begin a branch.

| Variant | Code only it needs | Files | Lines |
|---|---|---|---|
| graph | its loop | 1 | 9 |
| langgraph | its loop | 3 | 342 |
| langgraph | saving, resuming, branching and deleting runs | 32 | 667 |

## Where the variants differ, or did not always pass

| Question | Deciding | one-search | search | graph | langgraph | Variants differ | Why it failed |
|---|---|---|---|---|---|---|---|
| change-of-mind | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| one-of-a-kind | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| small-offer | no | 0/3 | 2/3 | 2/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; search: must cite: mica:4(4); graph: must cite: mica:4(4) |
| emt-significant | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| bank-own-funds | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| dollar-payments | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| emt-cash-in-fee | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; one-search: must cite: mica:49(6), mica:46(1)(a), mica:55 |
| reseller-bonus | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| fixed-costs | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| giveaway-wallet | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: must cite: mica:4(3)(a) |
| dollar-coin-licence | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| bankrupt-us-issuer | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: must cite: genius:11(a)(1) |
| us-government-guarantee | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| interest-eu-and-us | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; one-search: must cite: mica:50(1) |
| backing-eu-and-us | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| redemption-fee-eu-and-us | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| issuers-eu-and-us | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| does-mine-comply | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| significant-token-of-a-bank | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| exempt-issuer-capital | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND; one-search: must cite: emd:4 |
| outside-custody | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: must cite: mica:37(3) |
| foreign-reserve-reports | yes | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| mica-start | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
| basket-cash-in | no | 0/3 | 3/3 | 3/3 | 3/3 | yes | one-search: outcome: expected ANSWERED, got NOT_FOUND |
