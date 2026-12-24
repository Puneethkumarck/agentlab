# Answers before and after a change

Written by `./gradlew :agents:regulation:reportRuns` from saved runs; do not edit. The variant `graph` answered with claude-opus-5-5. A question counts as passed when it passed in more than half of its results. Acts held before: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18. Acts held now: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18, psa 2023-06-01. Runs from before: 2026-12-22T144848Z, 2026-12-22T160646Z, 2026-12-22T162451Z, 2026-12-23T135511Z, 2026-12-23T142345Z, 2026-12-23T143832Z. The prompt or other settings may have changed too, so a difference need not come from the acts. The [README](../README.md#evals) says how a question passes.

## What the later runs cost

| Run | Day | Questions | Cost (USD, with the judge) |
|---|---|---|---|
| 2026-12-24T141615Z | 2026-12-24 | 23 | 1.0881 |
| 2026-12-24T142103Z | 2026-12-24 | 38 | 2.0536 |
| 2026-12-24T142948Z | 2026-12-24 | 23 | 1.1146 |
| 2026-12-24T143442Z | 2026-12-24 | 38 | 2.1968 |
| 2026-12-24T144336Z | 2026-12-24 | 23 | 1.0493 |
| 2026-12-24T144805Z | 2026-12-24 | 38 | 2.1121 |

In all 9.6146 USD.

## The questions asked before and now

| Measure | Before | Now |
|---|---|---|
| Questions passed | 49/49 (100%) | 49/49 (100%) |
| Cost per question (USD, without the judge) | 0.0438 | 0.0467 |
| Tokens, median | 14488 | 16387 |
| Tokens, highest | 55324 | 49220 |
| Time, median | 9.2 s | 9.5 s |

## Questions passed

| Set | Questions | Passed before | Passed now | Deciding questions | Passed before | Passed now |
|---|---|---|---|---|---|---|
| first | 37 | 37 | 37 | 11 | 11 | 11 |
| harder | 12 | 12 | 12 | 6 | 6 | 6 |
| Japan | 12 | - | 12 | 2 | - | 2 |

## Questions that did not pass each time

| Question | Set | Deciding | Before | Now | Why it failed before | Why it failed now |
|---|---|---|---|---|---|---|
| small-offer | first | no | 2/3 | 3/3 | must cite: mica:4(4) | - |
| unapproved-foreign-issuer | harder | yes | 3/3 | 2/3 | - | must cite: genius:18(a) |
| jp-bank-own-coin | Japan | no | - | 2/3 | - | outcome: expected ANSWERED, got BUDGET_EXHAUSTED |

## Questions that name no jurisdiction

They hold no name of a country, a union, an authority or an act. A legal term that only one jurisdiction has still points to it. A run may use 60000 tokens.

| Question | Passed before | Passed now | Tokens before, highest | Tokens now, highest | Acts cited now, in each result | Term of one jurisdiction |
|---|---|---|---|---|---|---|
| emt-interest | 3/3 | 3/3 | 11308 | 13968 | emd, mica; emd, mica; emd, mica | e-money |
| emt-redemption | 3/3 | 3/3 | 19775 | 17014 | mica; mica; mica | e-money |
| art-reserve | 3/3 | 3/3 | 8034 | 9038 | mica; mica; mica | asset-referenced token |
| change-of-mind | 3/3 | 3/3 | 13549 | 23274 | mica; mica; mica | - |
| custody-loss | 3/3 | 3/3 | 7810 | 26265 | mica; mica; mica | - |
| emt-deposits | 3/3 | 3/3 | 33078 | 49220 | mica; mica; mica | e-money |
| define-art | 3/3 | 3/3 | 9543 | 10970 | mica; mica; mica | asset-referenced token |
| define-retail-holder | 3/3 | 3/3 | 5891 | 6654 | mica; mica; mica | retail holder |
| bank-own-funds | 3/3 | 3/3 | 13440 | 14633 | mica; mica; mica | asset-referenced token |
| emt-cash-in-fee | 3/3 | 3/3 | 23449 | 15998 | emd, mica; emd, mica; mica | e-money |
| reseller-bonus | 3/3 | 3/3 | 14111 | 15273 | emd, mica; emd, mica; emd, mica | e-money |
| fixed-costs | 3/3 | 3/3 | 13906 | 15438 | mica; mica; mica | asset-referenced token |
| giveaway-wallet | 3/3 | 3/3 | 17725 | 32329 | mica, psa; mica; mica | - |
| prepaid-card-fee | 3/3 | 3/3 | 12754 | 16069 | emd; emd; emd | e-money |
| e-money-licence-capital | 3/3 | 3/3 | 14519 | 16010 | emd; emd, mica; emd | electronic money |
| small-token-issuer | 3/3 | 3/3 | 20850 | 23224 | emd, mica; emd, mica; emd, mica | e-money |
| paid-by-card | 3/3 | 3/3 | 39944 | 32279 | emd, mica; emd, mica; emd, mica | e-money |
| significant-token-of-a-bank | 3/3 | 3/3 | 40335 | 37099 | mica; mica; mica | - |
| outside-custody | 3/3 | 3/3 | 15849 | 22920 | mica; mica; mica | electronic money |
| emt-recovery-plan | 3/3 | 3/3 | 8226 | 8830 | mica; mica; mica | e-money |
| emt-white-paper-loss | 3/3 | 3/3 | 13088 | 14577 | mica; mica; mica | e-money |
| custody-anywhere | - | 3/3 | - | 30088 | genius, mica, psa; genius, mica, psa; genius, mica, psa | - |
| custodian-capital | 3/3 | 3/3 | 55324 | 49219 | none; none; none | - |

## Questions that were not asked before

| Question | Kind | Deciding | Passed | Acts cited, in each result | Cost (USD, without the judge) | Tokens, highest | Why it failed |
|---|---|---|---|---|---|---|---|
| custody-anywhere | direct | no | 3/3 | genius, mica, psa; genius, mica, psa; genius, mica, psa | 0.0745 | 30088 | - |
| jp-definition | definition | no | 3/3 | psa; psa; psa | 0.0300 | 17389 | - |
| jp-swiss-exchange | direct | no | 3/3 | psa; psa; psa | 0.0781 | 38055 | - |
| jp-dealer-keeps-yen | direct | no | 3/3 | psa; psa; psa | 0.0414 | 21328 | - |
| jp-bank-own-coin | direct | no | 2/3 | psa; none; psa | 0.0944 | 60100 | outcome: expected ANSWERED, got BUDGET_EXHAUSTED |
| jp-unregistered-dealer | second-provision | yes | 3/3 | psa; psa; psa | 0.0735 | 38624 | - |
| jp-cheating-dealer | second-provision | yes | 3/3 | psa; psa; psa | 0.0254 | 8988 | - |
| jp-prepaid-backing | near-miss | no | 3/3 | psa; psa; psa | 0.0262 | 9256 | - |
| jp-lost-transfer | near-miss | no | 3/3 | psa; psa; psa | 0.0352 | 15415 | - |
| soliciting-eu-and-japan | direct | no | 3/3 | mica, psa; mica, psa; mica, psa | 0.0650 | 27969 | - |
| jp-transfer-limit | not-found | no | 3/3 | none; none; none | 0.0289 | 14774 | - |
| singapore-licence | not-found | no | 3/3 | none; none; none | 0.0262 | 15280 | - |
