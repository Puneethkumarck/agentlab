# Answers before and after a change

Written by `./gradlew :agents:regulation:reportRuns` from saved runs; do not edit. The variant `graph` answered with claude-opus-5-5. A question counts as passed when it passed in more than half of its results. Acts held before: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18, psa 2023-06-01. Acts held now: mica 2024-01-09, emd 2018-01-13, genius 2025-07-18, psa 2023-06-01. Runs from before: 2026-12-24T141615Z, 2026-12-24T142948Z, 2026-12-24T144336Z. The prompt or other settings may have changed too, so a difference need not come from the acts. The [README](../README.md#evals) says how a question passes.

## What the later runs cost

| Run | Day | Questions | Cost (USD, with the judge) |
|---|---|---|---|
| 2026-12-24T171007Z | 2026-12-24 | 5 | 0.3648 |
| 2026-12-24T171212Z | 2026-12-24 | 8 | 0.5075 |
| 2026-12-24T171503Z | 2026-12-24 | 8 | 0.4057 |
| 2026-12-24T171724Z | 2026-12-24 | 7 | 0.2348 |
| 2026-12-24T171907Z | 2026-12-24 | 5 | 0.3320 |
| 2026-12-24T172059Z | 2026-12-24 | 8 | 0.4943 |
| 2026-12-24T172333Z | 2026-12-24 | 8 | 0.3963 |
| 2026-12-24T172549Z | 2026-12-24 | 7 | 0.2314 |
| 2026-12-24T172733Z | 2026-12-24 | 4 | 0.3321 |
| 2026-12-24T172911Z | 2026-12-24 | 4 | 0.2378 |
| 2026-12-24T173039Z | 2026-12-24 | 4 | 0.2468 |
| 2026-12-24T173223Z | 2026-12-24 | 3 | 0.1984 |
| 2026-12-24T173349Z | 2026-12-24 | 3 | 0.0968 |
| 2026-12-24T173501Z | 2026-12-24 | 3 | 0.1280 |
| 2026-12-24T173627Z | 2026-12-24 | 3 | 0.1114 |
| 2026-12-24T173732Z | 2026-12-24 | 2 | 0.0509 |
| 2026-12-24T173810Z | 2026-12-24 | 2 | 0.0332 |

In all 4.4021 USD.

## The questions asked before and now

| Measure | Before | Now |
|---|---|---|
| Questions passed | 23/23 (100%) | 23/23 (100%) |
| Cost per question (USD, without the judge) | 0.0425 | 0.0471 |
| Tokens, median | 15718 | 16563 |
| Tokens, highest | 49220 | 50966 |
| Time, median | 8.5 s | 11.4 s |

## Questions passed

| Set | Questions | Passed before | Passed now | Deciding questions | Passed before | Passed now |
|---|---|---|---|---|---|---|
| first | 20 | 18 of 18 | 20 | 7 | 7 | 7 |
| harder | 4 | 4 | 4 | 2 | 2 | 2 |
| Japan | 4 | 1 of 1 | 4 | 0 | - | - |

## Questions that did not pass each time

Every question passed each time.

## Questions that name no jurisdiction

They hold no name of a country, a union, an authority or an act. A legal term that only one jurisdiction has still points to it. A run may use 60000 tokens.

| Question | Passed before | Passed now | Tokens before, highest | Tokens now, highest | Acts cited before, in each result | Acts cited now, in each result | Term of one jurisdiction |
|---|---|---|---|---|---|---|---|
| giveaway-wallet | 3/3 | 3/3 | 32329 | 42757 | mica, psa; mica; mica | mica, psa; mica, psa; mica, psa | - |
| custody-anywhere | 3/3 | 3/3 | 30088 | 26454 | genius, mica, psa; genius, mica, psa; genius, mica, psa | genius, mica, psa; genius, mica, psa; genius, mica, psa | - |
| custodian-capital | 3/3 | 3/3 | 49219 | 43769 | none; none; none | none; none; none | - |
| change-of-mind | 3/3 | 3/3 | 23274 | 26785 | mica; mica; mica | mica; mica; mica | - |
| custody-loss | 3/3 | 3/3 | 26265 | 26260 | mica; mica; mica | mica; mica; mica | - |
| reseller-bonus | 3/3 | 3/3 | 15273 | 19886 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; mica | e-money |
| small-token-issuer | 3/3 | 3/3 | 23224 | 17017 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| paid-by-card | 3/3 | 3/3 | 32279 | 25445 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| significant-token-of-a-bank | 3/3 | 3/3 | 37099 | 30458 | mica; mica; mica | mica; mica; mica | - |
| outside-custody | 3/3 | 3/3 | 22920 | 24132 | mica; mica; mica | mica; mica; mica | electronic money |
| emt-interest | 3/3 | 3/3 | 13968 | 13640 | emd, mica; emd, mica; emd, mica | emd, mica; emd, mica; emd, mica | e-money |
| emt-redemption | 3/3 | 3/3 | 17014 | 23710 | mica; mica; mica | mica; mica; mica | e-money |
| art-reserve | 3/3 | 3/3 | 9038 | 9531 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| emt-deposits | 3/3 | 3/3 | 49220 | 50966 | mica; mica; mica | mica; mica; mica | e-money |
| fixed-costs | 3/3 | 3/3 | 15438 | 16067 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| prepaid-card-fee | 3/3 | 3/3 | 16069 | 14461 | emd; emd; emd | emd; emd; emd | e-money |
| define-art | 3/3 | 3/3 | 10970 | 11510 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| define-retail-holder | 3/3 | 3/3 | 6654 | 7027 | mica; mica; mica | mica; mica; mica | retail holder |
| bank-own-funds | 3/3 | 3/3 | 14633 | 15639 | mica; mica; mica | mica; mica; mica | asset-referenced token |
| emt-cash-in-fee | 3/3 | 3/3 | 15998 | 24599 | emd, mica; emd, mica; mica | mica; mica; mica | e-money |
| e-money-licence-capital | 3/3 | 3/3 | 16010 | 16697 | emd; emd, mica; emd | emd; emd; emd | electronic money |
| emt-recovery-plan | 3/3 | 3/3 | 8830 | 9352 | mica; mica; mica | mica; mica; mica | e-money |
| emt-white-paper-loss | 3/3 | 3/3 | 14577 | 8964 | mica; mica; mica | mica; mica; mica | e-money |

## Questions that were not asked before

| Question | Kind | Deciding | Passed | Acts cited, in each result | Cost (USD, without the judge) | Tokens, highest | Why it failed |
|---|---|---|---|---|---|---|---|
| jp-swiss-exchange | direct | no | 3/3 | psa; psa; psa | 0.0562 | 26148 | - |
| singapore-licence | not-found | no | 3/3 | none; none; none | 0.0228 | 15822 | - |
| soliciting-eu-and-japan | direct | no | 3/3 | mica, psa; mica, psa; mica, psa | 0.0681 | 29293 | - |
| backing-eu-and-us | direct | no | 3/3 | emd, genius, mica; emd, genius, mica; emd, genius, mica | 0.0793 | 44803 | - |
| sale-tax | not-found | no | 3/3 | none; none; none | 0.0238 | 14724 | - |
