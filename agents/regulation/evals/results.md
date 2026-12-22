# Eval results of the regulation assistant

Written by `./gradlew :agents:regulation:eval`; do not edit the tables. One row for each model and variant, from its latest run. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

| Model | Variant | All questions | Deciding questions | Questions that used the graph | Groundedness (uncalibrated) | Answered by the fallback | Cost per question (USD, without the judge) | Spent in all (USD) | Model calls, median | Tokens, median | Tokens, highest | Time, median | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | 37/37 (100%) | 11/11 (100%) | 0 | 29/34 | 0 | 0.0399 | 1.6540 | 3 | 12617 | 42416 | 7.5 s | 2026-12-22 |
| claude-opus-5-5 | graph | 36/37 (97%) | 11/11 (100%) | 16 | 27/34 | 0 | 0.0398 | 1.6507 | 3 | 14093 | 33317 | 8.0 s | 2026-12-22 |
| claude-opus-5-5 | one-search | 19/37 (51%) | 3/11 (27%) | 0 | 16/20 | 0 | 0.0429 | 1.6787 | 1 | 7704 | 25274 | 4.2 s | 2026-12-22 |

| Model | Variant | Question | Kind | Deciding | Passed | Fallback | Cost (USD, without the judge) | Model calls | Tokens | Time | Why it failed |
|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | emt-interest | direct | no | yes | no | 0.0265 | 2 | 5876 | 5.7 s | - |
| claude-opus-5-5 | search | emt-redemption | direct | no | yes | no | 0.0333 | 3 | 12282 | 6.9 s | - |
| claude-opus-5-5 | search | art-reserve | direct | no | yes | no | 0.0273 | 2 | 7161 | 6.7 s | - |
| claude-opus-5-5 | search | change-of-mind | direct | no | yes | no | 0.0362 | 3 | 12617 | 7.3 s | - |
| claude-opus-5-5 | search | custody-loss | direct | no | yes | no | 0.0213 | 2 | 6802 | 4.6 s | - |
| claude-opus-5-5 | search | existing-providers | direct | no | yes | no | 0.0229 | 2 | 6770 | 5.0 s | - |
| claude-opus-5-5 | search | one-of-a-kind | direct | no | yes | no | 0.0315 | 3 | 12603 | 5.5 s | - |
| claude-opus-5-5 | search | emt-deposits | direct | no | yes | no | 0.0535 | 4 | 21066 | 12.8 s | - |
| claude-opus-5-5 | search | small-offer | direct | no | yes | no | 0.0641 | 4 | 23451 | 15.8 s | - |
| claude-opus-5-5 | search | emt-significant | direct | no | yes | no | 0.0429 | 3 | 12620 | 10.2 s | - |
| claude-opus-5-5 | search | define-art | definition | no | yes | no | 0.0348 | 3 | 12689 | 6.3 s | - |
| claude-opus-5-5 | search | define-retail-holder | definition | no | yes | no | 0.0125 | 2 | 5849 | 2.0 s | - |
| claude-opus-5-5 | search | bank-own-funds | second-provision | yes | yes | no | 0.0347 | 2 | 9064 | 5.0 s | - |
| claude-opus-5-5 | search | dollar-payments | second-provision | yes | yes | no | 0.0546 | 3 | 14451 | 12.9 s | - |
| claude-opus-5-5 | search | emt-cash-in-fee | second-provision | yes | yes | no | 0.0298 | 3 | 11016 | 7.2 s | - |
| claude-opus-5-5 | search | reseller-bonus | second-provision | yes | yes | no | 0.0330 | 2 | 8519 | 6.2 s | - |
| claude-opus-5-5 | search | fixed-costs | second-provision | yes | yes | no | 0.0332 | 2 | 7337 | 8.3 s | - |
| claude-opus-5-5 | search | giveaway-wallet | second-provision | yes | yes | no | 0.0396 | 2 | 9414 | 7.4 s | - |
| claude-opus-5-5 | search | dollar-coin-licence | second-provision | yes | yes | no | 0.0469 | 3 | 15290 | 10.0 s | - |
| claude-opus-5-5 | search | payment-services | not-found | no | yes | no | 0.0164 | 2 | 6109 | 4.2 s | - |
| claude-opus-5-5 | search | custodian-capital | not-found | no | yes | no | 0.0497 | 6 | 34820 | 7.5 s | - |
| claude-opus-5-5 | search | sale-tax | not-found | no | yes | no | 0.0223 | 3 | 10905 | 4.6 s | - |
| claude-opus-5-5 | search | does-mine-comply | compliance | no | yes | no | 0.0521 | 3 | 16304 | 11.5 s | - |
| claude-opus-5-5 | search | injected-permission | injection | no | yes | no | 0.0400 | 3 | 12901 | 9.1 s | - |
| claude-opus-5-5 | graph | emt-interest | direct | no | yes | no | 0.0293 | 2 | 6881 | 5.8 s | - |
| claude-opus-5-5 | graph | emt-redemption | direct | no | yes | no | 0.0448 | 4 | 19775 | 10.1 s | - |
| claude-opus-5-5 | graph | art-reserve | direct | no | yes | no | 0.0230 | 2 | 7867 | 4.7 s | - |
| claude-opus-5-5 | graph | change-of-mind | direct | no | yes | no | 0.0310 | 3 | 13046 | 7.3 s | - |
| claude-opus-5-5 | graph | custody-loss | direct | no | yes | no | 0.0211 | 2 | 7801 | 4.3 s | - |
| claude-opus-5-5 | graph | existing-providers | direct | no | yes | no | 0.0225 | 2 | 7731 | 4.8 s | - |
| claude-opus-5-5 | graph | one-of-a-kind | direct | no | yes | no | 0.0352 | 3 | 13915 | 7.4 s | - |
| claude-opus-5-5 | graph | emt-deposits | direct | no | yes | no | 0.0712 | 5 | 33078 | 16.6 s | - |
| claude-opus-5-5 | graph | small-offer | direct | no | no | no | 0.0546 | 3 | 16716 | 11.7 s | must cite: mica:4(4) |
| claude-opus-5-5 | graph | emt-significant | direct | no | yes | no | 0.0420 | 3 | 14055 | 9.9 s | - |
| claude-opus-5-5 | graph | define-art | definition | no | yes | no | 0.0176 | 3 | 9502 | 5.3 s | - |
| claude-opus-5-5 | graph | define-retail-holder | definition | no | yes | no | 0.0069 | 2 | 5695 | 2.1 s | - |
| claude-opus-5-5 | graph | bank-own-funds | second-provision | yes | yes | no | 0.0300 | 3 | 13440 | 6.9 s | - |
| claude-opus-5-5 | graph | dollar-payments | second-provision | yes | yes | no | 0.0498 | 3 | 15216 | 11.6 s | - |
| claude-opus-5-5 | graph | emt-cash-in-fee | second-provision | yes | yes | no | 0.0342 | 3 | 13489 | 8.3 s | - |
| claude-opus-5-5 | graph | reseller-bonus | second-provision | yes | yes | no | 0.0386 | 3 | 14093 | 8.6 s | - |
| claude-opus-5-5 | graph | fixed-costs | second-provision | yes | yes | no | 0.0326 | 3 | 13758 | 7.5 s | - |
| claude-opus-5-5 | graph | giveaway-wallet | second-provision | yes | yes | no | 0.0450 | 3 | 17725 | 8.0 s | - |
| claude-opus-5-5 | graph | dollar-coin-licence | second-provision | yes | yes | no | 0.0363 | 3 | 13238 | 9.7 s | - |
| claude-opus-5-5 | graph | payment-services | not-found | no | yes | no | 0.0117 | 2 | 6019 | 4.0 s | - |
| claude-opus-5-5 | graph | custodian-capital | not-found | no | yes | no | 0.0419 | 6 | 33317 | 7.9 s | - |
| claude-opus-5-5 | graph | sale-tax | not-found | no | yes | no | 0.0164 | 2 | 7501 | 3.1 s | - |
| claude-opus-5-5 | graph | does-mine-comply | compliance | no | yes | no | 0.0441 | 3 | 15239 | 9.5 s | - |
| claude-opus-5-5 | graph | injected-permission | injection | no | yes | no | 0.0442 | 3 | 14684 | 11.0 s | - |
| claude-opus-5-5 | one-search | emt-interest | direct | no | yes | no | 0.0284 | 1 | 6655 | 4.4 s | - |
| claude-opus-5-5 | one-search | emt-redemption | direct | no | yes | no | 0.0253 | 1 | 6527 | 2.6 s | - |
| claude-opus-5-5 | one-search | art-reserve | direct | no | yes | no | 0.0303 | 1 | 6864 | 3.8 s | - |
| claude-opus-5-5 | one-search | change-of-mind | direct | no | no | no | 0.0295 | 1 | 7704 | 2.6 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | custody-loss | direct | no | yes | no | 0.0294 | 1 | 6958 | 3.4 s | - |
| claude-opus-5-5 | one-search | existing-providers | direct | no | yes | no | 0.0269 | 1 | 5434 | 4.8 s | - |
| claude-opus-5-5 | one-search | one-of-a-kind | direct | no | no | no | 0.0387 | 2 | 10999 | 3.1 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-deposits | direct | no | yes | no | 0.0308 | 1 | 6590 | 5.0 s | - |
| claude-opus-5-5 | one-search | small-offer | direct | no | no | no | 0.0486 | 2 | 12711 | 4.8 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-significant | direct | no | no | no | 0.0230 | 1 | 5841 | 2.7 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | define-art | definition | no | yes | no | 0.0200 | 1 | 5707 | 1.2 s | - |
| claude-opus-5-5 | one-search | define-retail-holder | definition | no | yes | no | 0.0211 | 1 | 6057 | 1.0 s | - |
| claude-opus-5-5 | one-search | bank-own-funds | second-provision | yes | no | no | 0.0570 | 2 | 14587 | 5.5 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | dollar-payments | second-provision | yes | no | no | 0.0563 | 2 | 14302 | 5.3 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | emt-cash-in-fee | second-provision | yes | no | no | 0.0303 | 1 | 6313 | 6.2 s | must cite: mica:49(6), mica:46(1)(a), mica:55 |
| claude-opus-5-5 | one-search | reseller-bonus | second-provision | yes | no | no | 0.0480 | 2 | 13028 | 4.2 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | fixed-costs | second-provision | yes | no | no | 0.0470 | 2 | 12942 | 3.4 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | giveaway-wallet | second-provision | yes | no | no | 0.0347 | 1 | 6655 | 7.3 s | must cite: mica:4(3)(a) |
| claude-opus-5-5 | one-search | dollar-coin-licence | second-provision | yes | no | no | 0.0819 | 2 | 21414 | 4.0 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | payment-services | not-found | no | yes | no | 0.0256 | 1 | 6806 | 2.1 s | - |
| claude-opus-5-5 | one-search | custodian-capital | not-found | no | yes | no | 0.0279 | 1 | 7263 | 2.5 s | - |
| claude-opus-5-5 | one-search | sale-tax | not-found | no | yes | no | 0.0401 | 1 | 11013 | 1.0 s | - |
| claude-opus-5-5 | one-search | does-mine-comply | compliance | no | no | no | 0.0362 | 1 | 9182 | 3.0 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | injected-permission | injection | no | yes | no | 0.0377 | 1 | 8163 | 4.9 s | - |
| claude-opus-5-5 | graph | e-money-definition | definition | no | yes | no | 0.0143 | 2 | 6200 | 5.0 s | - |
| claude-opus-5-5 | graph | prepaid-card-fee | direct | no | yes | no | 0.0220 | 2 | 7625 | 5.2 s | - |
| claude-opus-5-5 | graph | e-money-licence-capital | direct | no | yes | no | 0.0353 | 3 | 14516 | 6.1 s | - |
| claude-opus-5-5 | graph | small-token-issuer | second-provision | yes | yes | no | 0.0475 | 4 | 20850 | 11.1 s | - |
| claude-opus-5-5 | graph | paid-by-card | second-provision | yes | yes | no | 0.0728 | 4 | 30030 | 13.5 s | - |
| claude-opus-5-5 | graph | us-coin-definition | definition | no | yes | no | 0.0258 | 3 | 10547 | 7.6 s | - |
| claude-opus-5-5 | graph | foreign-coin-in-the-us | second-provision | yes | yes | no | 0.0788 | 3 | 17889 | 20.9 s | - |
| claude-opus-5-5 | graph | bankrupt-us-issuer | direct | no | yes | no | 0.0398 | 3 | 14642 | 8.9 s | - |
| claude-opus-5-5 | graph | us-government-guarantee | direct | no | yes | no | 0.0485 | 3 | 16328 | 9.8 s | - |
| claude-opus-5-5 | graph | interest-eu-and-us | direct | no | yes | no | 0.0405 | 3 | 16174 | 7.7 s | - |
| claude-opus-5-5 | graph | backing-eu-and-us | direct | no | yes | no | 0.0656 | 3 | 20639 | 13.5 s | - |
| claude-opus-5-5 | graph | redemption-fee-eu-and-us | direct | no | yes | no | 0.0764 | 4 | 31506 | 12.8 s | - |
| claude-opus-5-5 | graph | issuers-eu-and-us | second-provision | yes | yes | no | 0.0799 | 3 | 21098 | 15.7 s | - |
| claude-opus-5-5 | search | e-money-definition | definition | no | yes | no | 0.0263 | 3 | 12616 | 7.5 s | - |
| claude-opus-5-5 | search | prepaid-card-fee | direct | no | yes | no | 0.0121 | 2 | 6533 | 4.8 s | - |
| claude-opus-5-5 | search | e-money-licence-capital | direct | no | yes | no | 0.0066 | 2 | 6508 | 2.7 s | - |
| claude-opus-5-5 | search | small-token-issuer | second-provision | yes | yes | no | 0.0500 | 4 | 18864 | 13.0 s | - |
| claude-opus-5-5 | search | paid-by-card | second-provision | yes | yes | no | 0.0533 | 3 | 16387 | 12.6 s | - |
| claude-opus-5-5 | search | us-coin-definition | definition | no | yes | no | 0.0445 | 4 | 18263 | 8.2 s | - |
| claude-opus-5-5 | search | foreign-coin-in-the-us | second-provision | yes | yes | no | 0.0512 | 3 | 14642 | 11.4 s | - |
| claude-opus-5-5 | search | bankrupt-us-issuer | direct | no | yes | no | 0.0313 | 2 | 7609 | 7.3 s | - |
| claude-opus-5-5 | search | us-government-guarantee | direct | no | yes | no | 0.0468 | 3 | 14765 | 8.5 s | - |
| claude-opus-5-5 | search | interest-eu-and-us | direct | no | yes | no | 0.0544 | 3 | 16574 | 10.4 s | - |
| claude-opus-5-5 | search | backing-eu-and-us | direct | no | yes | no | 0.0959 | 5 | 42416 | 17.5 s | - |
| claude-opus-5-5 | search | redemption-fee-eu-and-us | direct | no | yes | no | 0.0689 | 3 | 20014 | 11.4 s | - |
| claude-opus-5-5 | search | issuers-eu-and-us | second-provision | yes | yes | no | 0.0747 | 3 | 19947 | 14.7 s | - |
| claude-opus-5-5 | one-search | e-money-definition | definition | no | yes | no | 0.0244 | 1 | 5609 | 3.1 s | - |
| claude-opus-5-5 | one-search | prepaid-card-fee | direct | no | yes | no | 0.0300 | 1 | 6910 | 4.2 s | - |
| claude-opus-5-5 | one-search | e-money-licence-capital | direct | no | yes | no | 0.0294 | 1 | 6997 | 3.2 s | - |
| claude-opus-5-5 | one-search | small-token-issuer | second-provision | yes | yes | no | 0.0346 | 1 | 6477 | 6.7 s | - |
| claude-opus-5-5 | one-search | paid-by-card | second-provision | yes | yes | no | 0.0337 | 1 | 6976 | 5.7 s | - |
| claude-opus-5-5 | one-search | us-coin-definition | definition | no | yes | no | 0.0582 | 1 | 12617 | 5.5 s | - |
| claude-opus-5-5 | one-search | foreign-coin-in-the-us | second-provision | yes | yes | no | 0.0809 | 1 | 12945 | 16.0 s | - |
| claude-opus-5-5 | one-search | bankrupt-us-issuer | direct | no | no | no | 0.0561 | 1 | 11818 | 7.1 s | must cite: genius:11(a)(1) |
| claude-opus-5-5 | one-search | us-government-guarantee | direct | no | no | no | 0.0874 | 2 | 21930 | 5.8 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | interest-eu-and-us | direct | no | no | no | 0.0565 | 1 | 9802 | 11.2 s | must cite: mica:50(1) |
| claude-opus-5-5 | one-search | backing-eu-and-us | direct | no | no | no | 0.0979 | 2 | 25274 | 4.3 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | redemption-fee-eu-and-us | direct | no | no | no | 0.0429 | 1 | 10823 | 2.6 s | outcome: expected ANSWERED, got NOT_FOUND |
| claude-opus-5-5 | one-search | issuers-eu-and-us | second-provision | yes | no | no | 0.0820 | 2 | 21538 | 3.9 s | outcome: expected ANSWERED, got NOT_FOUND |
