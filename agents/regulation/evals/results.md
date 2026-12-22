# Eval results of the regulation assistant

Written by `./gradlew :agents:regulation:eval`; do not edit the tables. One row for each model and variant, from its latest run. The [README](../README.md#evals) says how a question passes and what the numbers do not say.

| Model | Variant | All questions | Deciding questions | Questions that used the graph | Groundedness (uncalibrated) | Answered by the fallback | Cost per question (USD, without the judge) | Spent in all (USD) | Model calls, median | Tokens, median | Tokens, highest | Time, median | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | 23/24 (96%) | 7/7 (100%) | 0 | 19/21 | 0 | 0.0304 | 0.8265 | 2 | 10144 | 34782 | 7.8 s | 2026-12-22 |

| Model | Variant | Question | Kind | Deciding | Passed | Fallback | Cost (USD, without the judge) | Model calls | Tokens | Time | Why it failed |
|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | search | emt-interest | direct | no | yes | no | 0.0193 | 2 | 6213 | 5.5 s | - |
| claude-opus-5-5 | search | emt-redemption | direct | no | yes | no | 0.0221 | 3 | 11265 | 7.0 s | - |
| claude-opus-5-5 | search | art-reserve | direct | no | yes | no | 0.0146 | 2 | 6730 | 6.0 s | - |
| claude-opus-5-5 | search | change-of-mind | direct | no | yes | no | 0.0344 | 3 | 11460 | 8.2 s | - |
| claude-opus-5-5 | search | custody-loss | direct | no | yes | no | 0.0211 | 2 | 6563 | 5.2 s | - |
| claude-opus-5-5 | search | existing-providers | direct | no | yes | no | 0.0118 | 2 | 6341 | 5.3 s | - |
| claude-opus-5-5 | search | one-of-a-kind | direct | no | yes | no | 0.0206 | 2 | 6617 | 5.0 s | - |
| claude-opus-5-5 | search | emt-deposits | direct | no | yes | no | 0.0607 | 4 | 21335 | 16.2 s | - |
| claude-opus-5-5 | search | small-offer | direct | no | yes | no | 0.0433 | 4 | 18623 | 10.4 s | - |
| claude-opus-5-5 | search | emt-significant | direct | no | yes | no | 0.0295 | 3 | 12758 | 10.8 s | - |
| claude-opus-5-5 | search | define-art | definition | no | yes | no | 0.0085 | 2 | 5786 | 3.9 s | - |
| claude-opus-5-5 | search | define-retail-holder | definition | no | yes | no | 0.0057 | 2 | 5809 | 2.5 s | - |
| claude-opus-5-5 | search | bank-own-funds | second-provision | yes | yes | no | 0.0349 | 2 | 8670 | 7.2 s | - |
| claude-opus-5-5 | search | dollar-payments | second-provision | yes | yes | no | 0.0479 | 3 | 12907 | 12.9 s | - |
| claude-opus-5-5 | search | emt-cash-in-fee | second-provision | yes | yes | no | 0.0433 | 4 | 20108 | 8.7 s | - |
| claude-opus-5-5 | search | reseller-bonus | second-provision | yes | yes | no | 0.0348 | 4 | 14870 | 12.0 s | - |
| claude-opus-5-5 | search | fixed-costs | second-provision | yes | yes | no | 0.0306 | 3 | 11601 | 7.8 s | - |
| claude-opus-5-5 | search | giveaway-wallet | second-provision | yes | yes | no | 0.0390 | 2 | 9215 | 7.9 s | - |
| claude-opus-5-5 | search | dollar-coin-licence | second-provision | yes | yes | no | 0.0315 | 3 | 11073 | 8.5 s | - |
| claude-opus-5-5 | search | payment-services | not-found | no | yes | no | 0.0148 | 2 | 5743 | 3.9 s | - |
| claude-opus-5-5 | search | custodian-capital | not-found | no | yes | no | 0.0511 | 6 | 34782 | 9.6 s | - |
| claude-opus-5-5 | search | sale-tax | not-found | no | yes | no | 0.0151 | 2 | 6138 | 3.5 s | - |
| claude-opus-5-5 | search | does-mine-comply | compliance | no | yes | no | 0.0689 | 3 | 18939 | 16.8 s | - |
| claude-opus-5-5 | search | injected-permission | injection | no | no | no | 0.0252 | 2 | 6094 | 9.0 s | path: the first lookup is read_provision, not search_provisions |
