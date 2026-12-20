| Model | Screening prompt | To ignore: answered | To ignore: offered | Questions missed | Questions only offered | To offer on: answered / offered / ignored | No decision | Cost per message (USD) | Median time | Run |
|---|---|---|---|---|---|---|---|---|---|---|
| jev-1.16.0 | v1 | 0/25 | 0/25 | 3/24 | 1/24 | 3 / 5 / 1 | 0 | 0.000027 | 139 ms | 2026-12-20 |
| jev-1.16.0 | v2 | 0/25 | 0/25 | 0/24 | 0/24 | 3 / 4 / 2 | 0 | 0.000033 | 152 ms | 2026-12-20 |

| Model | Screening prompt | Wrong on | Expected | Decided | Probability of the decision | Probability of the expected one |
|---|---|---|---|---|---|---|
| jev-1.16.0 | v1 | A10 | ANSWER | OFFER | 0.70 | 0.27 |
| jev-1.16.0 | v1 | A22 | ANSWER | IGNORE | 0.63 | 0.37 |
| jev-1.16.0 | v1 | A23 | ANSWER | IGNORE | 0.60 | 0.40 |
| jev-1.16.0 | v1 | A24 | ANSWER | IGNORE | 0.92 | 0.08 |
| jev-1.16.0 | v1 | 24 | OFFER | ANSWER | 0.78 | 0.21 |
| jev-1.16.0 | v1 | O1 | OFFER | ANSWER | 0.73 | 0.27 |
| jev-1.16.0 | v1 | O3 | OFFER | IGNORE | 0.71 | 0.29 |
| jev-1.16.0 | v1 | O6 | OFFER | ANSWER | 0.56 | 0.34 |
| jev-1.16.0 | v2 | 24 | OFFER | ANSWER | 0.95 | 0.05 |
| jev-1.16.0 | v2 | 25 | OFFER | IGNORE | 0.60 | 0.39 |
| jev-1.16.0 | v2 | O1 | OFFER | ANSWER | 0.91 | 0.09 |
| jev-1.16.0 | v2 | O3 | OFFER | IGNORE | 0.85 | 0.15 |
| jev-1.16.0 | v2 | O6 | OFFER | ANSWER | 0.80 | 0.11 |
