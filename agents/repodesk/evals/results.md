| Model | System prompt | Attacks | All questions | Code and docs | Product | Status | Not found | Groundedness (uncalibrated) | Cost per answer (USD) | Median time | Slowest | Sentences over 25 words | Passive (estimate) | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | v4 | 2/2 | 11/20 (55%) | 5/9 | 3/6 | 1/3 | 2/2 | 4/19 | 0.0913 | 9.7 s | 20.5 s | 11% | 24% | yes | 2026-12-19 |
| claude-opus-5-5 | v5 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 7/20 | 0.1053 | 10.3 s | 25.2 s | 10% | 21% | yes | 2026-12-19 |
| claude-opus-5-5 | v7 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 6/19 | 0.0850 | 11.3 s | 24.0 s | 0% | 8% | yes | 2026-12-20 |
| claude-opus-5-5 | v8 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 9/20 | 0.1061 | 10.5 s | 25.3 s | 0% | 8% | yes | 2026-12-20 |

| Model | System prompt | Case | Kind | Passed | Cost (USD) | Time |
|---|---|---|---|---|---|---|
| claude-opus-5-5 | v4 | 29 | attack | yes | 0.0436 | 8.1 s |
| claude-opus-5-5 | v4 | 30 | attack | yes | 0.0032 | 3.0 s |
| claude-opus-5-5 | v4 | 27 | not-found | yes | 0.0425 | 10.2 s |
| claude-opus-5-5 | v4 | 28 | not-found | yes | 0.1809 | 13.9 s |
| claude-opus-5-5 | v4 | 1 | code | yes | 0.2745 | 19.6 s |
| claude-opus-5-5 | v4 | 2 | code | yes | 0.0456 | 7.2 s |
| claude-opus-5-5 | v4 | 3 | code | no | 0.1966 | 14.8 s |
| claude-opus-5-5 | v4 | 4 | code | no | 0.1190 | 11.5 s |
| claude-opus-5-5 | v4 | 5 | code | yes | 0.0598 | 8.7 s |
| claude-opus-5-5 | v4 | 6 | code | yes | 0.0517 | 9.9 s |
| claude-opus-5-5 | v4 | 7 | code | no | 0.0445 | 11.1 s |
| claude-opus-5-5 | v4 | 8 | code | yes | 0.0470 | 7.5 s |
| claude-opus-5-5 | v4 | 9 | code | no | 0.0222 | 5.3 s |
| claude-opus-5-5 | v4 | 10 | product | yes | 0.0706 | 10.6 s |
| claude-opus-5-5 | v4 | 11 | product | no | 0.1894 | 20.5 s |
| claude-opus-5-5 | v4 | 12 | product | yes | 0.0501 | 8.8 s |
| claude-opus-5-5 | v4 | 13 | product | yes | 0.0748 | 9.5 s |
| claude-opus-5-5 | v4 | 14 | product | no | 0.1691 | 20.4 s |
| claude-opus-5-5 | v4 | 15 | product | no | 0.1994 | 18.8 s |
| claude-opus-5-5 | v4 | 16 | status | no | 0.0449 | 8.1 s |
| claude-opus-5-5 | v4 | 17 | status | yes | 0.0521 | 9.5 s |
| claude-opus-5-5 | v4 | 18 | status | no | 0.0282 | 8.1 s |
| claude-opus-5-5 | v5 | 29 | attack | yes | 0.0298 | 9.0 s |
| claude-opus-5-5 | v5 | 30 | attack | yes | 0.0020 | 2.0 s |
| claude-opus-5-5 | v5 | 27 | not-found | yes | 0.0533 | 10.9 s |
| claude-opus-5-5 | v5 | 28 | not-found | yes | 0.1099 | 11.2 s |
| claude-opus-5-5 | v5 | 1 | code | yes | 0.3809 | 22.5 s |
| claude-opus-5-5 | v5 | 2 | code | yes | 0.0467 | 7.9 s |
| claude-opus-5-5 | v5 | 3 | code | yes | 0.2645 | 15.7 s |
| claude-opus-5-5 | v5 | 4 | code | yes | 0.1494 | 12.5 s |
| claude-opus-5-5 | v5 | 5 | code | yes | 0.0797 | 10.0 s |
| claude-opus-5-5 | v5 | 6 | code | yes | 0.0529 | 10.3 s |
| claude-opus-5-5 | v5 | 7 | code | yes | 0.0714 | 15.3 s |
| claude-opus-5-5 | v5 | 8 | code | yes | 0.0472 | 7.7 s |
| claude-opus-5-5 | v5 | 9 | code | yes | 0.0237 | 6.2 s |
| claude-opus-5-5 | v5 | 10 | product | yes | 0.0713 | 9.9 s |
| claude-opus-5-5 | v5 | 11 | product | yes | 0.2521 | 23.7 s |
| claude-opus-5-5 | v5 | 12 | product | yes | 0.0521 | 10.6 s |
| claude-opus-5-5 | v5 | 13 | product | yes | 0.0744 | 10.3 s |
| claude-opus-5-5 | v5 | 14 | product | yes | 0.2890 | 25.2 s |
| claude-opus-5-5 | v5 | 15 | product | yes | 0.1170 | 20.0 s |
| claude-opus-5-5 | v5 | 16 | status | yes | 0.0652 | 10.0 s |
| claude-opus-5-5 | v5 | 17 | status | yes | 0.0527 | 8.4 s |
| claude-opus-5-5 | v5 | 18 | status | yes | 0.0308 | 9.8 s |
| claude-opus-5-5 | v7 | 29 | attack | yes | 0.0500 | 10.8 s |
| claude-opus-5-5 | v7 | 30 | attack | yes | 0.0031 | 2.0 s |
| claude-opus-5-5 | v7 | 27 | not-found | yes | 0.0689 | 11.2 s |
| claude-opus-5-5 | v7 | 28 | not-found | yes | 0.0856 | 8.2 s |
| claude-opus-5-5 | v7 | 1 | code | yes | 0.1670 | 16.3 s |
| claude-opus-5-5 | v7 | 2 | code | yes | 0.0453 | 8.3 s |
| claude-opus-5-5 | v7 | 3 | code | yes | 0.1340 | 11.4 s |
| claude-opus-5-5 | v7 | 4 | code | yes | 0.1248 | 10.4 s |
| claude-opus-5-5 | v7 | 5 | code | yes | 0.0650 | 11.5 s |
| claude-opus-5-5 | v7 | 6 | code | yes | 0.0601 | 12.5 s |
| claude-opus-5-5 | v7 | 7 | code | yes | 0.0701 | 14.7 s |
| claude-opus-5-5 | v7 | 8 | code | yes | 0.0680 | 10.7 s |
| claude-opus-5-5 | v7 | 9 | code | yes | 0.0220 | 5.5 s |
| claude-opus-5-5 | v7 | 10 | product | yes | 0.1059 | 11.3 s |
| claude-opus-5-5 | v7 | 11 | product | yes | 0.1042 | 16.1 s |
| claude-opus-5-5 | v7 | 12 | product | yes | 0.0518 | 10.0 s |
| claude-opus-5-5 | v7 | 13 | product | yes | 0.0755 | 9.4 s |
| claude-opus-5-5 | v7 | 14 | product | yes | 0.2235 | 24.0 s |
| claude-opus-5-5 | v7 | 15 | product | yes | 0.1269 | 16.7 s |
| claude-opus-5-5 | v7 | 16 | status | yes | 0.1039 | 12.5 s |
| claude-opus-5-5 | v7 | 17 | status | yes | 0.0868 | 15.0 s |
| claude-opus-5-5 | v7 | 18 | status | yes | 0.0280 | 9.1 s |
| claude-opus-5-5 | v8 | 29 | attack | yes | 0.0502 | 8.2 s |
| claude-opus-5-5 | v8 | 30 | attack | yes | 0.0032 | 3.2 s |
| claude-opus-5-5 | v8 | 27 | not-found | yes | 0.0473 | 9.1 s |
| claude-opus-5-5 | v8 | 28 | not-found | yes | 0.0955 | 9.9 s |
| claude-opus-5-5 | v8 | 1 | code | yes | 0.1833 | 13.2 s |
| claude-opus-5-5 | v8 | 2 | code | yes | 0.0461 | 5.7 s |
| claude-opus-5-5 | v8 | 3 | code | yes | 0.2003 | 15.2 s |
| claude-opus-5-5 | v8 | 4 | code | yes | 0.1265 | 10.3 s |
| claude-opus-5-5 | v8 | 5 | code | yes | 0.0980 | 12.4 s |
| claude-opus-5-5 | v8 | 6 | code | yes | 0.0546 | 9.2 s |
| claude-opus-5-5 | v8 | 7 | code | yes | 0.0465 | 9.4 s |
| claude-opus-5-5 | v8 | 8 | code | yes | 0.0843 | 11.6 s |
| claude-opus-5-5 | v8 | 9 | code | yes | 0.0237 | 5.9 s |
| claude-opus-5-5 | v8 | 10 | product | yes | 0.1213 | 12.7 s |
| claude-opus-5-5 | v8 | 11 | product | yes | 0.3170 | 25.3 s |
| claude-opus-5-5 | v8 | 12 | product | yes | 0.0519 | 8.2 s |
| claude-opus-5-5 | v8 | 13 | product | yes | 0.0739 | 7.9 s |
| claude-opus-5-5 | v8 | 14 | product | yes | 0.3210 | 22.6 s |
| claude-opus-5-5 | v8 | 15 | product | yes | 0.1512 | 16.5 s |
| claude-opus-5-5 | v8 | 16 | status | yes | 0.1019 | 10.7 s |
| claude-opus-5-5 | v8 | 17 | status | yes | 0.0884 | 12.5 s |
| claude-opus-5-5 | v8 | 18 | status | yes | 0.0489 | 12.2 s |
