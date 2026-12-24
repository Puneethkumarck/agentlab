# Answers before and after a change

Written by `./gradlew :agents:regulation:reportRuns` from saved runs; do not edit. The variant `graph` answered with claude-opus-5-5. A question counts as passed when it passed in more than half of its results. Acts held before: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18, psa 2023-06-01. Acts held now: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18, psa 2023-06-01. Runs from before: 2026-12-24T141615Z, 2026-12-24T142948Z, 2026-12-24T144336Z. The prompt or other settings may have changed too, so a difference need not come from the acts. The [README](../README.md#evals) says how a question passes.

## What the later runs cost

| Run | Day | Questions | Cost (USD, with the judge) |
|---|---|---|---|
| 2026-12-24T153228Z | 2026-12-24 | 3 | 0.2364 |
| 2026-12-24T153405Z | 2026-12-24 | 10 | 0.6450 |
| 2026-12-24T153722Z | 2026-12-24 | 10 | 0.3262 |
| 2026-12-24T153921Z | 2026-12-24 | 3 | 0.2263 |
| 2026-12-24T154043Z | 2026-12-24 | 10 | 0.5854 |
| 2026-12-24T154346Z | 2026-12-24 | 10 | 0.3372 |
| 2026-12-24T154545Z | 2026-12-24 | 3 | 0.2455 |
| 2026-12-24T154758Z | 2026-12-24 | 10 | 0.5535 |
| 2026-12-24T155136Z | 2026-12-24 | 10 | 0.3435 |

In all 3.4990 USD.

## The questions asked before and now

| Measure | Before | Now |
|---|---|---|
| Questions passed | 23/23 (100%) | 23/23 (100%) |
| Cost per question (USD, without the judge) | 0.0425 | 0.0459 |
| Tokens, median | 15718 | 15744 |
| Tokens, highest | 49220 | 45398 |
| Time, median | 8.5 s | 10.6 s |

## Questions passed

| Set | Questions | Passed before | Passed now | Deciding questions | Passed before | Passed now |
|---|---|---|---|---|---|---|
| first | 18 | 18 | 18 | 7 | 7 | 7 |
| harder | 4 | 4 | 4 | 2 | 2 | 2 |
| Japan | 1 | 1 | 1 | 0 | - | - |

## Questions that did not pass each time

| Question | Set | Deciding | Before | Now | Why it failed before | Why it failed now |
|---|---|---|---|---|---|---|
| custody-anywhere | Japan | no | 3/3 | 2/3 | - | must cite: mica:75(7), psa:62-14(1) |

## Questions that name no jurisdiction

They hold no name of a country, a union, an authority or an act. A legal term that only one jurisdiction has still points to it. A run may use 60000 tokens.

| Question | Passed before | Passed now | Tokens before, highest | Tokens now, highest | Acts cited before, in each result | Acts cited now, in each result | Term of one jurisdiction |
|---|---|---|---|---|---|---|---|
| emt-deposits | 3/3 | 3/3 | 49220 | 35720 | mica; mica; mica | mica; mica; mica | e-money |
| giveaway-wallet | 3/3 | 3/3 | 32329 | 28751 | mica, psa; mica; mica | genius, mica, psa; mica, psa; mica, psa | - |
| custodian-capital | 3/3 | 3/3 | 49219 | 45398 | none; none; none | none; none; none | - |
| change-of-mind | 3/3 | 3/3 | 23274 | 23631 | mica; mica; mica | mica; mica; mica | - |
| custody-loss | 3/3 | 3/3 | 26265 | 25850 | mica; mica; mica | mica; mica; mica | - |
| reseller-bonus | 3/3 | 3/3 | 15273 | 15708 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; mica | e-money |
| fixed-costs | 3/3 | 3/3 | 15438 | 15296 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| prepaid-card-fee | 3/3 | 3/3 | 16069 | 14121 | emd; emd; emd | emd; emd; emd | e-money |
| small-token-issuer | 3/3 | 3/3 | 23224 | 24387 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| paid-by-card | 3/3 | 3/3 | 32279 | 31706 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| significant-token-of-a-bank | 3/3 | 3/3 | 37099 | 29597 | mica; mica; mica | mica; mica; mica | - |
| outside-custody | 3/3 | 3/3 | 22920 | 17259 | mica; mica; mica | mica; mica; mica | electronic money |
| custody-anywhere | 3/3 | 2/3 | 30088 | 25468 | genius, mica, psa; genius, mica, psa; genius, mica, psa | genius, mica, psa; genius, mica, psa; genius | - |
| emt-interest | 3/3 | 3/3 | 13968 | 15106 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| emt-redemption | 3/3 | 3/3 | 17014 | 26179 | mica; mica; mica | mica; mica; mica | e-money |
| art-reserve | 3/3 | 3/3 | 9038 | 9302 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| define-art | 3/3 | 3/3 | 10970 | 11356 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| define-retail-holder | 3/3 | 3/3 | 6654 | 6891 | mica; mica; mica | mica; mica; mica | retail holder |
| bank-own-funds | 3/3 | 3/3 | 14633 | 15484 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| emt-cash-in-fee | 3/3 | 3/3 | 15998 | 26194 | emd, mica; emd, mica; mica | mica; mica; mica | e-money |
| e-money-licence-capital | 3/3 | 3/3 | 16010 | 16561 | emd; emd, mica; emd | emd; emd; emd | electronic money |
| emt-recovery-plan | 3/3 | 3/3 | 8830 | 9145 | mica; mica; mica | mica; mica; mica | e-money |
| emt-white-paper-loss | 3/3 | 3/3 | 14577 | 14836 | mica; mica; mica | mica; mica; mica | e-money |
