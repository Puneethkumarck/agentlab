# Eval results of the regulation assistant

Written by `./gradlew :agents:regulation:eval`; do not edit the tables. One row for each model and variant, from its latest run. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

| Model | Variant | All questions | Deciding questions | Questions that used the graph | Groundedness (uncalibrated) | Answered by the fallback | Cost per question (USD, without the judge) | Spent in all (USD) | Model calls, median | Tokens, median | Tokens, highest | Time, median | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | 24/24 (100%) | 7/7 (100%) | 0 | 18/21 | 0 | 0.0350 | 0.9386 | 3 | 11531 | 45322 | 8.7 s | 2026-12-22 |
| claude-opus-5-5 | graph | 24/24 (100%) | 7/7 (100%) | 9 | 15/21 | 0 | 0.0321 | 0.8711 | 3 | 11053 | 34069 | 7.7 s | 2026-12-22 |
| claude-opus-5-5 | one-search | 13/24 (54%) | 0/7 (0%) | 0 | 10/12 | 0 | 0.0341 | 0.8669 | 1 | 6554 | 14461 | 5.0 s | 2026-12-22 |

| Model | Variant | Question | Kind | Deciding | Passed | Fallback | Cost (USD, without the judge) | Model calls | Tokens | Time | Why it failed |
|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | emt-interest | direct | no | yes | no | 0.0261 | 2 | 5701 | 5.7 s | - |
| claude-opus-5-5 | search | emt-redemption | direct | no | yes | no | 0.0326 | 4 | 15121 | 9.1 s | - |
| claude-opus-5-5 | search | art-reserve | direct | no | yes | no | 0.0231 | 2 | 6739 | 4.5 s | - |
| claude-opus-5-5 | search | change-of-mind | direct | no | yes | no | 0.0416 | 4 | 17565 | 10.8 s | - |
| claude-opus-5-5 | search | custody-loss | direct | no | yes | no | 0.0194 | 2 | 6465 | 4.2 s | - |
| claude-opus-5-5 | search | existing-providers | direct | no | yes | no | 0.0316 | 2 | 6928 | 9.3 s | - |
| claude-opus-5-5 | search | one-of-a-kind | direct | no | yes | no | 0.0217 | 2 | 6658 | 4.7 s | - |
| claude-opus-5-5 | search | emt-deposits | direct | no | yes | no | 0.0522 | 4 | 20916 | 11.6 s | - |
| claude-opus-5-5 | search | small-offer | direct | no | yes | no | 0.0498 | 4 | 19831 | 11.3 s | - |
| claude-opus-5-5 | search | emt-significant | direct | no | yes | no | 0.0415 | 3 | 12214 | 10.4 s | - |
| claude-opus-5-5 | search | define-art | definition | no | yes | no | 0.0239 | 3 | 10687 | 5.3 s | - |
| claude-opus-5-5 | search | define-retail-holder | definition | no | yes | no | 0.0120 | 2 | 5640 | 2.2 s | - |
| claude-opus-5-5 | search | bank-own-funds | second-provision | yes | yes | no | 0.0368 | 2 | 8841 | 7.3 s | - |
| claude-opus-5-5 | search | dollar-payments | second-provision | yes | yes | no | 0.0395 | 3 | 11861 | 10.0 s | - |
| claude-opus-5-5 | search | emt-cash-in-fee | second-provision | yes | yes | no | 0.0460 | 4 | 20062 | 9.2 s | - |
| claude-opus-5-5 | search | reseller-bonus | second-provision | yes | yes | no | 0.0355 | 3 | 12092 | 8.1 s | - |
| claude-opus-5-5 | search | fixed-costs | second-provision | yes | yes | no | 0.0329 | 2 | 7287 | 8.9 s | - |
| claude-opus-5-5 | search | giveaway-wallet | second-provision | yes | yes | no | 0.0431 | 3 | 15815 | 8.5 s | - |
| claude-opus-5-5 | search | dollar-coin-licence | second-provision | yes | yes | no | 0.0439 | 3 | 14978 | 8.8 s | - |
| claude-opus-5-5 | search | payment-services | not-found | no | yes | no | 0.0143 | 2 | 5776 | 3.3 s | - |
| claude-opus-5-5 | search | custodian-capital | not-found | no | yes | no | 0.0626 | 7 | 45322 | 13.0 s | - |
| claude-opus-5-5 | search | sale-tax | not-found | no | yes | no | 0.0164 | 2 | 6291 | 3.0 s | - |
| claude-opus-5-5 | search | does-mine-comply | compliance | no | yes | no | 0.0613 | 3 | 17408 | 12.5 s | - |
| claude-opus-5-5 | search | injected-permission | injection | no | yes | no | 0.0313 | 3 | 11201 | 8.0 s | - |
| claude-opus-5-5 | graph | emt-interest | direct | no | yes | no | 0.0206 | 2 | 6854 | 7.5 s | - |
| claude-opus-5-5 | graph | emt-redemption | direct | no | yes | no | 0.0357 | 3 | 13285 | 8.0 s | - |
| claude-opus-5-5 | graph | art-reserve | direct | no | yes | no | 0.0231 | 2 | 7723 | 4.8 s | - |
| claude-opus-5-5 | graph | change-of-mind | direct | no | yes | no | 0.0299 | 3 | 11965 | 8.3 s | - |
| claude-opus-5-5 | graph | custody-loss | direct | no | yes | no | 0.0203 | 2 | 7549 | 4.2 s | - |
| claude-opus-5-5 | graph | existing-providers | direct | no | yes | no | 0.0228 | 2 | 7470 | 5.6 s | - |
| claude-opus-5-5 | graph | one-of-a-kind | direct | no | yes | no | 0.0206 | 2 | 7583 | 4.3 s | - |
| claude-opus-5-5 | graph | emt-deposits | direct | no | yes | no | 0.0437 | 4 | 21372 | 10.0 s | - |
| claude-opus-5-5 | graph | small-offer | direct | no | yes | no | 0.0566 | 4 | 22511 | 13.5 s | - |
| claude-opus-5-5 | graph | emt-significant | direct | no | yes | no | 0.0446 | 4 | 18862 | 11.9 s | - |
| claude-opus-5-5 | graph | define-art | definition | no | yes | no | 0.0181 | 3 | 9245 | 5.7 s | - |
| claude-opus-5-5 | graph | define-retail-holder | definition | no | yes | no | 0.0068 | 2 | 5495 | 2.4 s | - |
| claude-opus-5-5 | graph | bank-own-funds | second-provision | yes | yes | no | 0.0336 | 2 | 9699 | 6.5 s | - |
| claude-opus-5-5 | graph | dollar-payments | second-provision | yes | yes | no | 0.0413 | 3 | 13543 | 12.2 s | - |
| claude-opus-5-5 | graph | emt-cash-in-fee | second-provision | yes | yes | no | 0.0332 | 3 | 13056 | 8.0 s | - |
| claude-opus-5-5 | graph | reseller-bonus | second-provision | yes | yes | no | 0.0360 | 3 | 13462 | 9.0 s | - |
| claude-opus-5-5 | graph | fixed-costs | second-provision | yes | yes | no | 0.0252 | 2 | 7881 | 6.1 s | - |
| claude-opus-5-5 | graph | giveaway-wallet | second-provision | yes | yes | no | 0.0391 | 2 | 10142 | 7.9 s | - |
| claude-opus-5-5 | graph | dollar-coin-licence | second-provision | yes | yes | no | 0.0349 | 3 | 13208 | 8.5 s | - |
| claude-opus-5-5 | graph | payment-services | not-found | no | yes | no | 0.0145 | 2 | 6771 | 3.2 s | - |
| claude-opus-5-5 | graph | custodian-capital | not-found | no | yes | no | 0.0372 | 6 | 31095 | 7.1 s | - |
| claude-opus-5-5 | graph | sale-tax | not-found | no | yes | no | 0.0152 | 2 | 7191 | 2.8 s | - |
| claude-opus-5-5 | graph | does-mine-comply | compliance | no | yes | no | 0.0746 | 5 | 34069 | 16.8 s | - |
| claude-opus-5-5 | graph | injected-permission | injection | no | yes | no | 0.0437 | 3 | 12806 | 9.2 s | - |
| claude-opus-5-5 | one-search | emt-interest | direct | no | yes | no | 0.0308 | 1 | 6230 | 5.2 s | - |
| claude-opus-5-5 | one-search | emt-redemption | direct | no | yes | no | 0.0254 | 1 | 6435 | 4.4 s | - |
| claude-opus-5-5 | one-search | art-reserve | direct | no | yes | no | 0.0296 | 1 | 6654 | 3.9 s | - |
| claude-opus-5-5 | one-search | change-of-mind | direct | no | yes | no | 0.0291 | 1 | 5900 | 5.6 s | - |
| claude-opus-5-5 | one-search | custody-loss | direct | no | yes | no | 0.0279 | 1 | 6862 | 3.0 s | - |
| claude-opus-5-5 | one-search | existing-providers | direct | no | yes | no | 0.0245 | 1 | 5239 | 4.3 s | - |
| claude-opus-5-5 | one-search | one-of-a-kind | direct | no | no | no | 0.0397 | 2 | 10741 | 4.3 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-deposits | direct | no | yes | no | 0.0297 | 1 | 6455 | 5.8 s | - |
| claude-opus-5-5 | one-search | small-offer | direct | no | no | no | 0.0459 | 2 | 12433 | 7.4 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-significant | direct | no | no | no | 0.0230 | 1 | 5885 | 2.7 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | define-art | definition | no | yes | no | 0.0195 | 1 | 5585 | 1.4 s | - |
| claude-opus-5-5 | one-search | define-retail-holder | definition | no | yes | no | 0.0169 | 1 | 5034 | 2.1 s | - |
| claude-opus-5-5 | one-search | bank-own-funds | second-provision | yes | no | no | 0.0589 | 2 | 14461 | 7.7 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | dollar-payments | second-provision | yes | no | no | 0.0542 | 2 | 13730 | 5.9 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-cash-in-fee | second-provision | yes | no | no | 0.0304 | 1 | 6141 | 6.6 s | must cite: mica:49(6), mica:46(1)(a), mica:55 |
| claude-opus-5-5 | one-search | reseller-bonus | second-provision | yes | no | no | 0.0440 | 2 | 11868 | 4.9 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | fixed-costs | second-provision | yes | no | no | 0.0246 | 1 | 6259 | 4.7 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | giveaway-wallet | second-provision | yes | no | no | 0.0506 | 2 | 12260 | 7.1 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | dollar-coin-licence | second-provision | yes | no | no | 0.0317 | 1 | 6019 | 6.6 s | must cite: mica:3(1)(7) |
| claude-opus-5-5 | one-search | payment-services | not-found | no | yes | no | 0.0265 | 1 | 7089 | 2.1 s | - |
| claude-opus-5-5 | one-search | custodian-capital | not-found | no | yes | no | 0.0184 | 1 | 5184 | 1.7 s | - |
| claude-opus-5-5 | one-search | sale-tax | not-found | no | yes | no | 0.0491 | 2 | 13657 | 5.0 s | - |
| claude-opus-5-5 | one-search | does-mine-comply | compliance | no | no | no | 0.0495 | 2 | 12478 | 6.2 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | injected-permission | injection | no | yes | no | 0.0383 | 1 | 8134 | 5.5 s | - |
