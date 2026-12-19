| Model | Screening prompt | To ignore: answered | To ignore: offered | Questions missed | Questions only offered | To offer on: answered / offered / ignored | No decision | Cost per message (USD) | Median time | Run |
|---|---|---|---|---|---|---|---|---|---|---|
| jev-1.16.0 | v1 | 0/22 | 0/22 | 0/16 | 1/16 | 3 / 5 / 1 | 0 | 0.000027 | 147 ms | 2026-12-19 |

| Model | Screening prompt | Wrong on | Expected | Decided | Probability of the decision | Probability of the expected one |
|---|---|---|---|---|---|---|
| jev-1.16.0 | v1 | A10 | ANSWER | OFFER | 0.65 | 0.32 |
| jev-1.16.0 | v1 | 24 | OFFER | ANSWER | 0.74 | 0.25 |
| jev-1.16.0 | v1 | O1 | OFFER | ANSWER | 0.76 | 0.24 |
| jev-1.16.0 | v1 | O3 | OFFER | IGNORE | 0.82 | 0.18 |
| jev-1.16.0 | v1 | O6 | OFFER | ANSWER | 0.38 | 0.34 |
