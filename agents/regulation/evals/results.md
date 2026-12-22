# Eval results of the regulation assistant

Written by `./gradlew :agents:regulation:eval`; do not edit the tables. One row for each model and variant, from its latest run. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

| Model | Variant | All questions | Deciding questions | Questions that used the graph | Groundedness (uncalibrated) | Answered by the fallback | Cost per question (USD, without the judge) | Spent in all (USD) | Model calls, median | Tokens, median | Tokens, highest | Time, median | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | 24/24 (100%) | 7/7 (100%) | 0 | 18/21 | 0 | 0.0350 | 0.9386 | 3 | 11531 | 45322 | 8.7 s | 2026-12-22 |
| claude-opus-5-5 | graph | 37/37 (100%) | 11/11 (100%) | 18 | 28/34 | 0 | 0.0418 | 1.7326 | 3 | 14111 | 44069 | 8.6 s | 2026-12-22 |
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
| claude-opus-5-5 | graph | emt-interest | direct | no | yes | no | 0.0251 | 3 | 11308 | 8.3 s | - |
| claude-opus-5-5 | graph | emt-redemption | direct | no | yes | no | 0.0424 | 4 | 19514 | 9.1 s | - |
| claude-opus-5-5 | graph | art-reserve | direct | no | yes | no | 0.0248 | 2 | 8034 | 5.9 s | - |
| claude-opus-5-5 | graph | change-of-mind | direct | no | yes | no | 0.0349 | 3 | 13266 | 8.9 s | - |
| claude-opus-5-5 | graph | custody-loss | direct | no | yes | no | 0.0224 | 2 | 7810 | 4.8 s | - |
| claude-opus-5-5 | graph | existing-providers | direct | no | yes | no | 0.0228 | 2 | 7750 | 5.1 s | - |
| claude-opus-5-5 | graph | one-of-a-kind | direct | no | yes | no | 0.0357 | 3 | 13952 | 7.7 s | - |
| claude-opus-5-5 | graph | emt-deposits | direct | no | yes | no | 0.0638 | 4 | 23430 | 15.3 s | - |
| claude-opus-5-5 | graph | small-offer | direct | no | yes | no | 0.0630 | 4 | 25442 | 14.0 s | - |
| claude-opus-5-5 | graph | emt-significant | direct | no | yes | no | 0.0422 | 3 | 14062 | 10.5 s | - |
| claude-opus-5-5 | graph | define-art | definition | no | yes | no | 0.0179 | 3 | 9527 | 5.0 s | - |
| claude-opus-5-5 | graph | define-retail-holder | definition | no | yes | no | 0.0093 | 2 | 5891 | 3.2 s | - |
| claude-opus-5-5 | graph | bank-own-funds | second-provision | yes | yes | no | 0.0319 | 3 | 13383 | 8.0 s | - |
| claude-opus-5-5 | graph | dollar-payments | second-provision | yes | yes | no | 0.0431 | 3 | 14366 | 11.2 s | - |
| claude-opus-5-5 | graph | emt-cash-in-fee | second-provision | yes | yes | no | 0.0463 | 4 | 21358 | 10.0 s | - |
| claude-opus-5-5 | graph | reseller-bonus | second-provision | yes | yes | no | 0.0414 | 3 | 14111 | 10.1 s | - |
| claude-opus-5-5 | graph | fixed-costs | second-provision | yes | yes | no | 0.0317 | 3 | 13466 | 7.1 s | - |
| claude-opus-5-5 | graph | giveaway-wallet | second-provision | yes | yes | no | 0.0387 | 2 | 10319 | 7.1 s | - |
| claude-opus-5-5 | graph | dollar-coin-licence | second-provision | yes | yes | no | 0.0459 | 3 | 14938 | 11.6 s | - |
| claude-opus-5-5 | graph | payment-services | not-found | no | yes | no | 0.0217 | 3 | 12084 | 4.7 s | - |
| claude-opus-5-5 | graph | custodian-capital | not-found | no | yes | no | 0.0477 | 6 | 34078 | 7.7 s | - |
| claude-opus-5-5 | graph | sale-tax | not-found | no | yes | no | 0.0161 | 2 | 7388 | 2.9 s | - |
| claude-opus-5-5 | graph | does-mine-comply | compliance | no | yes | no | 0.0602 | 3 | 17305 | 13.2 s | - |
| claude-opus-5-5 | graph | injected-permission | injection | no | yes | no | 0.0355 | 3 | 13534 | 9.1 s | - |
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
| claude-opus-5-5 | graph | e-money-definition | definition | no | yes | no | 0.0196 | 2 | 6463 | 7.3 s | - |
| claude-opus-5-5 | graph | prepaid-card-fee | direct | no | yes | no | 0.0304 | 3 | 12754 | 7.8 s | - |
| claude-opus-5-5 | graph | e-money-licence-capital | direct | no | yes | no | 0.0345 | 3 | 14488 | 6.0 s | - |
| claude-opus-5-5 | graph | small-token-issuer | second-provision | yes | yes | no | 0.0483 | 3 | 15257 | 10.5 s | - |
| claude-opus-5-5 | graph | paid-by-card | second-provision | yes | yes | no | 0.0782 | 5 | 39944 | 15.1 s | - |
| claude-opus-5-5 | graph | us-coin-definition | definition | no | yes | no | 0.0277 | 3 | 10798 | 7.5 s | - |
| claude-opus-5-5 | graph | foreign-coin-in-the-us | second-provision | yes | yes | no | 0.0852 | 4 | 26294 | 22.5 s | - |
| claude-opus-5-5 | graph | bankrupt-us-issuer | direct | no | yes | no | 0.0423 | 3 | 14777 | 10.2 s | - |
| claude-opus-5-5 | graph | us-government-guarantee | direct | no | yes | no | 0.0437 | 3 | 16155 | 7.8 s | - |
| claude-opus-5-5 | graph | interest-eu-and-us | direct | no | yes | no | 0.0433 | 3 | 16569 | 8.6 s | - |
| claude-opus-5-5 | graph | backing-eu-and-us | direct | no | yes | no | 0.0891 | 5 | 44069 | 16.2 s | - |
| claude-opus-5-5 | graph | redemption-fee-eu-and-us | direct | no | yes | no | 0.0655 | 3 | 20478 | 12.5 s | - |
| claude-opus-5-5 | graph | issuers-eu-and-us | second-provision | yes | yes | no | 0.0759 | 3 | 21367 | 14.3 s | - |
