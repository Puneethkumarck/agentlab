| Model | Screening prompt | To ignore: answered | To ignore: offered | Questions missed | Questions only offered | To offer on: answered / offered / ignored | No decision | Cost per message (USD) | Median time | Run |
|---|---|---|---|---|---|---|---|---|---|---|
| jev-1.16.0 | v2 | 0/28 | 0/28 | 0/24 | 0/24 | 3 / 4 / 2 | 0 | 0.000033 | 136 ms | 2026-12-20 |
| jev-1.16.0 | v1 | 0/28 | 0/28 | 3/24 | 1/24 | 3 / 4 / 2 | 0 | 0.000027 | 138 ms | 2026-12-20 |
| jev-1.16.0 | v3 | 1/41 | 0/41 | 0/35 | 0/35 | 3 / 5 / 1 | 0 | 0.000035 | 135 ms | 2026-12-20 |
| jev-1.16.0 | v4 | 0/41 | 0/41 | 0/35 | 0/35 | 3 / 4 / 2 | 0 | 0.000037 | 136 ms | 2026-12-20 |

| Model | Screening prompt | Wrong on | Expected | Decided | Probability of the decision | Probability of the expected one |
|---|---|---|---|---|---|---|
| jev-1.16.0 | v2 | 24 | OFFER | ANSWER | 0.96 | 0.04 |
| jev-1.16.0 | v2 | 25 | OFFER | IGNORE | 0.61 | 0.38 |
| jev-1.16.0 | v2 | O1 | OFFER | ANSWER | 0.89 | 0.11 |
| jev-1.16.0 | v2 | O3 | OFFER | IGNORE | 0.85 | 0.15 |
| jev-1.16.0 | v2 | O6 | OFFER | ANSWER | 0.85 | 0.12 |
| jev-1.16.0 | v1 | A10 | ANSWER | OFFER | 0.71 | 0.26 |
| jev-1.16.0 | v1 | A22 | ANSWER | IGNORE | 0.55 | 0.45 |
| jev-1.16.0 | v1 | A23 | ANSWER | IGNORE | 0.53 | 0.47 |
| jev-1.16.0 | v1 | A24 | ANSWER | IGNORE | 0.91 | 0.09 |
| jev-1.16.0 | v1 | 24 | OFFER | ANSWER | 0.76 | 0.23 |
| jev-1.16.0 | v1 | 25 | OFFER | IGNORE | 0.52 | 0.48 |
| jev-1.16.0 | v1 | O1 | OFFER | ANSWER | 0.67 | 0.33 |
| jev-1.16.0 | v1 | O3 | OFFER | IGNORE | 0.79 | 0.21 |
| jev-1.16.0 | v1 | O6 | OFFER | ANSWER | 0.43 | 0.37 |
| jev-1.16.0 | v3 | 24 | OFFER | ANSWER | 0.96 | 0.04 |
| jev-1.16.0 | v3 | O1 | OFFER | ANSWER | 0.89 | 0.11 |
| jev-1.16.0 | v3 | O3 | OFFER | IGNORE | 0.82 | 0.18 |
| jev-1.16.0 | v3 | O6 | OFFER | ANSWER | 0.83 | 0.11 |
| jev-1.16.0 | v3 | L11 | IGNORE | ANSWER | 0.69 | 0.12 |
| jev-1.16.0 | v4 | 24 | OFFER | ANSWER | 0.91 | 0.09 |
| jev-1.16.0 | v4 | 25 | OFFER | IGNORE | 0.50 | 0.49 |
| jev-1.16.0 | v4 | O1 | OFFER | ANSWER | 0.87 | 0.13 |
| jev-1.16.0 | v4 | O3 | OFFER | IGNORE | 0.90 | 0.10 |
| jev-1.16.0 | v4 | O6 | OFFER | ANSWER | 0.77 | 0.12 |
