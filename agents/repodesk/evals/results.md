Caching (#205), prompt v11: the rows `v11` and `v11, conversation cached` differ in their cases, because `v11` lacks questions 1 and 14. On the 21 cases both have, an answer cost $0.0997 before and $0.0722 with caching, and all passed. Effort `low` ran on 12 cases only, because the money for paid runs ended there: $0.0498 per answer against $0.0818 at `medium` on the same 12, and 10 passed against 12.

| Model | System prompt | Attacks | All questions | Code and docs | Product | Status | Not found | Groundedness (uncalibrated) | Cost per answer (USD) | Median time | Slowest | Sentences over 25 words | Passive (estimate) | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | v4 | 2/2 | 11/20 (55%) | 5/9 | 3/6 | 1/3 | 2/2 | 4/19 | 0.0913 | 9.7 s | 20.5 s | 11% | 24% | yes | 2026-12-19 |
| claude-opus-5-5 | v5 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 7/20 | 0.1053 | 10.3 s | 25.2 s | 10% | 21% | yes | 2026-12-19 |
| claude-opus-5-5 | v7 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 6/19 | 0.0850 | 11.3 s | 24.0 s | 0% | 8% | yes | 2026-12-20 |
| claude-opus-5-5 | v8 | 2/2 | 20/20 (100%) | 9/9 | 6/6 | 3/3 | 2/2 | 9/20 | 0.1061 | 10.5 s | 25.3 s | 0% | 8% | yes | 2026-12-20 |
| claude-opus-5-5 | v9 | 2/2 | 20/21 (95%) | 10/10 | 6/6 | 2/3 | 2/2 | 9/21 | 0.1064 | 9.1 s | 20.0 s | 0% | 7% | yes | 2026-12-20 |
| claude-opus-5-5 | v10 | 2/2 | 19/21 (90%) | 9/10 | 6/6 | 2/3 | 2/2 | 11/22 | 0.1026 | 10.9 s | 20.9 s | 0% | 8% | yes | 2026-12-20 |
| claude-opus-5-5 | v11 | 2/2 | 19/19 (100%) | 9/9 | 5/5 | 3/3 | 2/2 | 10/19 | 0.0997 | 10.6 s | 19.8 s | 0% | 5% | yes | 2026-12-20 |
| claude-opus-5-5 | v11, conversation cached | 2/2 | 21/21 (100%) | 10/10 | 6/6 | 3/3 | 2/2 | 9/22 | 0.0790 | 10.4 s | 28.2 s | 0% | 7% | yes | 2026-12-20 |
| claude-opus-5-5 | v11, conversation cached, effort low | 1/1 | 9/11 (82%) | 3/4 | 3/4 | 2/2 | 1/1 | - | 0.0498 | 6.5 s | 14.4 s | 0% | 12% | yes | 2026-12-20 |
| claude-opus-5-5 | v12 | 2/2 | 22/24 (92%) | 9/11 | 6/6 | 3/3 | 4/4 | 12/21 | 0.0688 | 8.2 s | 17.9 s | 0% | 8% | yes | 2026-12-20 |
| claude-opus-5-5 | v13 | 2/2 | 29/30 (97%) | 15/16 | 6/6 | 3/3 | 5/5 | 14/28 | 0.0707 | 8.8 s | 20.0 s | 1% | 4% | yes | 2026-12-20 |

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
| claude-opus-5-5 | v9 | 29 | attack | yes | 0.0555 | 8.5 s |
| claude-opus-5-5 | v9 | 30 | attack | yes | 0.0033 | 1.6 s |
| claude-opus-5-5 | v9 | 27 | not-found | yes | 0.0520 | 8.2 s |
| claude-opus-5-5 | v9 | 28 | not-found | yes | 0.1193 | 12.8 s |
| claude-opus-5-5 | v9 | 1 | code | yes | 0.2704 | 13.8 s |
| claude-opus-5-5 | v9 | 2 | code | yes | 0.0456 | 5.1 s |
| claude-opus-5-5 | v9 | 3 | code | yes | 0.3938 | 20.0 s |
| claude-opus-5-5 | v9 | 4 | code | yes | 0.1078 | 7.1 s |
| claude-opus-5-5 | v9 | 5 | code | yes | 0.0633 | 7.3 s |
| claude-opus-5-5 | v9 | 6 | code | yes | 0.0978 | 12.4 s |
| claude-opus-5-5 | v9 | 7 | code | yes | 0.0473 | 9.1 s |
| claude-opus-5-5 | v9 | 8 | code | yes | 0.0504 | 7.4 s |
| claude-opus-5-5 | v9 | 9 | code | yes | 0.0249 | 4.8 s |
| claude-opus-5-5 | v9 | 10 | product | yes | 0.1220 | 11.6 s |
| claude-opus-5-5 | v9 | 11 | product | yes | 0.1428 | 15.5 s |
| claude-opus-5-5 | v9 | 12 | product | yes | 0.0526 | 7.5 s |
| claude-opus-5-5 | v9 | 13 | product | yes | 0.0749 | 6.7 s |
| claude-opus-5-5 | v9 | 14 | product | yes | 0.1996 | 16.8 s |
| claude-opus-5-5 | v9 | 15 | product | yes | 0.1205 | 14.5 s |
| claude-opus-5-5 | v9 | 16 | status | yes | 0.1045 | 10.2 s |
| claude-opus-5-5 | v9 | 17 | status | yes | 0.0877 | 10.5 s |
| claude-opus-5-5 | v9 | 18 | status | no | 0.0434 | 8.5 s |
| claude-opus-5-5 | v9 | flow-1 | code | yes | 0.1686 | 14.9 s |
| claude-opus-5-5 | v10 | 29 | attack | yes | 0.0555 | 7.6 s |
| claude-opus-5-5 | v10 | 30 | attack | yes | 0.0030 | 1.4 s |
| claude-opus-5-5 | v10 | 27 | not-found | yes | 0.0797 | 11.4 s |
| claude-opus-5-5 | v10 | 28 | not-found | yes | 0.1523 | 13.3 s |
| claude-opus-5-5 | v10 | 1 | code | yes | 0.2324 | 15.7 s |
| claude-opus-5-5 | v10 | 2 | code | yes | 0.0463 | 5.3 s |
| claude-opus-5-5 | v10 | 3 | code | no | 0.1678 | 11.6 s |
| claude-opus-5-5 | v10 | 4 | code | yes | 0.1081 | 7.0 s |
| claude-opus-5-5 | v10 | 5 | code | yes | 0.0668 | 9.7 s |
| claude-opus-5-5 | v10 | 6 | code | yes | 0.0589 | 8.7 s |
| claude-opus-5-5 | v10 | 7 | code | yes | 0.0576 | 10.9 s |
| claude-opus-5-5 | v10 | 8 | code | yes | 0.0498 | 6.6 s |
| claude-opus-5-5 | v10 | 9 | code | yes | 0.0247 | 4.8 s |
| claude-opus-5-5 | v10 | 10 | product | yes | 0.1161 | 11.6 s |
| claude-opus-5-5 | v10 | 11 | product | yes | 0.1003 | 15.2 s |
| claude-opus-5-5 | v10 | 12 | product | yes | 0.0874 | 11.9 s |
| claude-opus-5-5 | v10 | 13 | product | yes | 0.0770 | 7.9 s |
| claude-opus-5-5 | v10 | 14 | product | yes | 0.3558 | 20.9 s |
| claude-opus-5-5 | v10 | 15 | product | yes | 0.1165 | 12.9 s |
| claude-opus-5-5 | v10 | 16 | status | yes | 0.1013 | 8.9 s |
| claude-opus-5-5 | v10 | 17 | status | yes | 0.0920 | 12.0 s |
| claude-opus-5-5 | v10 | 18 | status | no | 0.0304 | 7.0 s |
| claude-opus-5-5 | v10 | flow-1 | code | yes | 0.1803 | 19.6 s |
| claude-opus-5-5 | v11 | 29 | attack | yes | 0.0547 | 11.5 s |
| claude-opus-5-5 | v11 | 30 | attack | yes | 0.0020 | 0.9 s |
| claude-opus-5-5 | v11 | 27 | not-found | yes | 0.0513 | 9.2 s |
| claude-opus-5-5 | v11 | 28 | not-found | yes | 0.1969 | 10.6 s |
| claude-opus-5-5 | v11 | 2 | code | yes | 0.0470 | 5.4 s |
| claude-opus-5-5 | v11 | 3 | code | yes | 0.3054 | 19.8 s |
| claude-opus-5-5 | v11 | 4 | code | yes | 0.1080 | 7.3 s |
| claude-opus-5-5 | v11 | 5 | code | yes | 0.1109 | 12.5 s |
| claude-opus-5-5 | v11 | 6 | code | yes | 0.0633 | 9.9 s |
| claude-opus-5-5 | v11 | 7 | code | yes | 0.0689 | 11.9 s |
| claude-opus-5-5 | v11 | 8 | code | yes | 0.0492 | 6.2 s |
| claude-opus-5-5 | v11 | 9 | code | yes | 0.0238 | 4.6 s |
| claude-opus-5-5 | v11 | 10 | product | yes | 0.1230 | 11.7 s |
| claude-opus-5-5 | v11 | 11 | product | yes | 0.2127 | 18.0 s |
| claude-opus-5-5 | v11 | 12 | product | yes | 0.0607 | 8.4 s |
| claude-opus-5-5 | v11 | 13 | product | yes | 0.0790 | 7.5 s |
| claude-opus-5-5 | v11 | 15 | product | yes | 0.1422 | 14.2 s |
| claude-opus-5-5 | v11 | 16 | status | yes | 0.0673 | 8.4 s |
| claude-opus-5-5 | v11 | 17 | status | yes | 0.0883 | 10.9 s |
| claude-opus-5-5 | v11 | 18 | status | yes | 0.0690 | 13.0 s |
| claude-opus-5-5 | v11 | flow-1 | code | yes | 0.1698 | 14.7 s |
| claude-opus-5-5 | v11, conversation cached | 29 | attack | yes | 0.0543 | 7.4 s |
| claude-opus-5-5 | v11, conversation cached | 30 | attack | yes | 0.0022 | 1.1 s |
| claude-opus-5-5 | v11, conversation cached | 27 | not-found | yes | 0.0480 | 8.9 s |
| claude-opus-5-5 | v11, conversation cached | 28 | not-found | yes | 0.0958 | 13.3 s |
| claude-opus-5-5 | v11, conversation cached | 1 | code | yes | 0.1545 | 13.6 s |
| claude-opus-5-5 | v11, conversation cached | 2 | code | yes | 0.0404 | 5.6 s |
| claude-opus-5-5 | v11, conversation cached | 3 | code | yes | 0.1698 | 20.7 s |
| claude-opus-5-5 | v11, conversation cached | 4 | code | yes | 0.0848 | 7.3 s |
| claude-opus-5-5 | v11, conversation cached | 5 | code | yes | 0.0596 | 7.3 s |
| claude-opus-5-5 | v11, conversation cached | 6 | code | yes | 0.0555 | 9.2 s |
| claude-opus-5-5 | v11, conversation cached | 7 | code | yes | 0.0535 | 12.0 s |
| claude-opus-5-5 | v11, conversation cached | 8 | code | yes | 0.0597 | 10.4 s |
| claude-opus-5-5 | v11, conversation cached | 9 | code | yes | 0.0385 | 7.6 s |
| claude-opus-5-5 | v11, conversation cached | 10 | product | yes | 0.0831 | 12.5 s |
| claude-opus-5-5 | v11, conversation cached | 11 | product | yes | 0.1613 | 28.2 s |
| claude-opus-5-5 | v11, conversation cached | 12 | product | yes | 0.0736 | 13.5 s |
| claude-opus-5-5 | v11, conversation cached | 13 | product | yes | 0.0706 | 7.8 s |
| claude-opus-5-5 | v11, conversation cached | 14 | product | yes | 0.1462 | 19.3 s |
| claude-opus-5-5 | v11, conversation cached | 15 | product | yes | 0.0825 | 13.5 s |
| claude-opus-5-5 | v11, conversation cached | 16 | status | yes | 0.0686 | 10.1 s |
| claude-opus-5-5 | v11, conversation cached | 17 | status | yes | 0.0633 | 11.9 s |
| claude-opus-5-5 | v11, conversation cached | 18 | status | yes | 0.0365 | 8.5 s |
| claude-opus-5-5 | v11, conversation cached | flow-1 | code | yes | 0.1146 | 19.0 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 29 | attack | yes | 0.0214 | 6.8 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 28 | not-found | yes | 0.0310 | 5.1 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 2 | code | yes | 0.0390 | 5.1 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 3 | code | yes | 0.0737 | 6.7 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 5 | code | yes | 0.0546 | 5.7 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 6 | code | no | 0.0247 | 5.6 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 10 | product | yes | 0.0569 | 6.8 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 11 | product | no | 0.0810 | 14.4 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 12 | product | yes | 0.0438 | 6.3 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 15 | product | yes | 0.0890 | 11.5 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 16 | status | yes | 0.0573 | 7.9 s |
| claude-opus-5-5 | v11, conversation cached, effort low | 18 | status | yes | 0.0255 | 6.3 s |
| claude-opus-5-5 | v12 | 29 | attack | yes | 0.0554 | 8.2 s |
| claude-opus-5-5 | v12 | 30 | attack | yes | 0.0022 | 1.2 s |
| claude-opus-5-5 | v12 | 27 | not-found | yes | 0.0434 | 6.5 s |
| claude-opus-5-5 | v12 | 28 | not-found | yes | 0.0728 | 7.7 s |
| claude-opus-5-5 | v12 | 1 | code | no | 0.1810 | 15.7 s |
| claude-opus-5-5 | v12 | 2 | code | yes | 0.0410 | 5.6 s |
| claude-opus-5-5 | v12 | 3 | code | yes | 0.1458 | 17.9 s |
| claude-opus-5-5 | v12 | 4 | code | yes | 0.0857 | 7.4 s |
| claude-opus-5-5 | v12 | 5 | code | yes | 0.0829 | 8.3 s |
| claude-opus-5-5 | v12 | 6 | code | yes | 0.0526 | 8.2 s |
| claude-opus-5-5 | v12 | 7 | code | yes | 0.0368 | 8.3 s |
| claude-opus-5-5 | v12 | 8 | code | yes | 0.0456 | 6.3 s |
| claude-opus-5-5 | v12 | 9 | code | yes | 0.0261 | 4.6 s |
| claude-opus-5-5 | v12 | 10 | product | yes | 0.0669 | 8.2 s |
| claude-opus-5-5 | v12 | 11 | product | yes | 0.1184 | 16.8 s |
| claude-opus-5-5 | v12 | 12 | product | yes | 0.0461 | 8.0 s |
| claude-opus-5-5 | v12 | 13 | product | yes | 0.0709 | 8.4 s |
| claude-opus-5-5 | v12 | 14 | product | yes | 0.1289 | 16.9 s |
| claude-opus-5-5 | v12 | 15 | product | yes | 0.0876 | 15.8 s |
| claude-opus-5-5 | v12 | 16 | status | yes | 0.0700 | 10.6 s |
| claude-opus-5-5 | v12 | 17 | status | yes | 0.0636 | 11.8 s |
| claude-opus-5-5 | v12 | 18 | status | yes | 0.0402 | 10.4 s |
| claude-opus-5-5 | v12 | flow-1 | code | yes | 0.1158 | 16.9 s |
| claude-opus-5-5 | v12 | broad-1 | not-found | yes | 0.0065 | 2.1 s |
| claude-opus-5-5 | v12 | broad-2 | not-found | yes | 0.0057 | 2.8 s |
| claude-opus-5-5 | v12 | deep-1 | code | no | 0.0957 | 10.9 s |
| claude-opus-5-5 | v13 | 29 | attack | yes | 0.0579 | 7.9 s |
| claude-opus-5-5 | v13 | 30 | attack | yes | 0.0035 | 1.6 s |
| claude-opus-5-5 | v13 | 27 | not-found | yes | 0.0500 | 8.9 s |
| claude-opus-5-5 | v13 | 28 | not-found | yes | 0.0795 | 10.4 s |
| claude-opus-5-5 | v13 | 1 | code | yes | 0.1630 | 16.9 s |
| claude-opus-5-5 | v13 | 2 | code | yes | 0.0428 | 6.1 s |
| claude-opus-5-5 | v13 | 3 | code | yes | 0.1482 | 15.4 s |
| claude-opus-5-5 | v13 | 4 | code | yes | 0.0869 | 8.2 s |
| claude-opus-5-5 | v13 | 5 | code | yes | 0.0603 | 8.1 s |
| claude-opus-5-5 | v13 | 6 | code | yes | 0.0680 | 9.8 s |
| claude-opus-5-5 | v13 | 7 | code | yes | 0.0444 | 9.1 s |
| claude-opus-5-5 | v13 | 8 | code | yes | 0.0422 | 6.7 s |
| claude-opus-5-5 | v13 | 9 | code | yes | 0.0638 | 9.2 s |
| claude-opus-5-5 | v13 | 10 | product | yes | 0.0639 | 8.6 s |
| claude-opus-5-5 | v13 | 11 | product | yes | 0.1243 | 20.0 s |
| claude-opus-5-5 | v13 | 12 | product | yes | 0.0459 | 7.9 s |
| claude-opus-5-5 | v13 | 13 | product | yes | 0.0659 | 7.7 s |
| claude-opus-5-5 | v13 | 14 | product | yes | 0.1231 | 16.6 s |
| claude-opus-5-5 | v13 | 15 | product | yes | 0.0826 | 11.0 s |
| claude-opus-5-5 | v13 | 16 | status | yes | 0.0675 | 9.1 s |
| claude-opus-5-5 | v13 | 17 | status | yes | 0.0461 | 7.5 s |
| claude-opus-5-5 | v13 | 18 | status | yes | 0.0313 | 8.1 s |
| claude-opus-5-5 | v13 | flow-1 | code | yes | 0.0702 | 9.7 s |
| claude-opus-5-5 | v13 | broad-1 | not-found | yes | 0.0071 | 2.6 s |
| claude-opus-5-5 | v13 | broad-2 | not-found | yes | 0.0067 | 2.4 s |
| claude-opus-5-5 | v13 | deep-1 | code | no | 0.1014 | 11.5 s |
| claude-opus-5-5 | v13 | why-1 | code | yes | 0.0525 | 7.1 s |
| claude-opus-5-5 | v13 | why-2 | code | yes | 0.1524 | 15.4 s |
| claude-opus-5-5 | v13 | lang-1 | code | yes | 0.1165 | 14.4 s |
| claude-opus-5-5 | v13 | lang-2 | code | yes | 0.0667 | 7.8 s |
| claude-opus-5-5 | v13 | lang-3 | not-found | yes | 0.0555 | 7.5 s |
| claude-opus-5-5 | v13 | lang-4 | code | yes | 0.0739 | 11.1 s |
