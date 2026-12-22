# News desk evals on the development day

Written by `./gradlew :agents:newsdesk:eval --args="development-day"` (needs `ANTHROPIC_API_KEY` and `NEWSDESK_CORPUS_DIR`): one row per variant and model, replaced on each run. The day is 2026-12-19, captured news with the owner's labels: 19 items, 4 of them in scope. The prompts are tuned on this day, so its scores flatter them. It does not say which variant is best; the eval days will (#105).

The columns are those of [`fixture-days-results.md`](fixture-days-results.md). With 4 items in scope, one missed item moves recall by 0.25.

| Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens | Editor pass rate | Rewrites per run | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 0/1 | 0.67 | 0.50 | 0.00 | 1/1 | 0.0326 | 7.8 s | 7.8 s | 0 | 1828 | - | - | yes | 2026-12-22 |
| chain | claude-opus-5-5 | 0/1 | 0.67 | 0.50 | 0.00 | 1/1 | 0.0504 | 11.3 s | 11.3 s | 0 | 3309 | - | - | yes | 2026-12-22 |
| route | claude-opus-5-5 | 0/1 | 0.67 | 0.50 | 0.00 | 1/1 | 0.0422 | 10.4 s | 10.4 s | 3298 | 2516 | - | - | yes | 2026-12-22 |
| parallel | claude-opus-5-5 | 0/1 | 0.67 | 0.50 | 0.50 | 1/1 | 0.1109 | 19.3 s | 19.3 s | 55319 | 947 | - | - | yes | 2026-12-22 |
| orchestrator-workers | claude-opus-5-5 | 0/1 | 0.50 | 0.25 | 0.00 | 1/1 | 0.0461 | 9.0 s | 9.0 s | 0 | 3822 | - | - | yes | 2026-12-22 |
| evaluator-optimizer | claude-opus-5-5 | 0/1 | 0.67 | 0.50 | 0.00 | 0/1 | 0.0714 | 14.5 s | 14.5 s | 0 | 3763 | 1.00 | 0.00 | yes | 2026-12-22 |

| Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 2026-12-19 | no | 0.67 | 0.50 | 0.00 |
| chain | claude-opus-5-5 | 2026-12-19 | no | 0.67 | 0.50 | 0.00 |
| route | claude-opus-5-5 | 2026-12-19 | no | 0.67 | 0.50 | 0.00 |
| parallel | claude-opus-5-5 | 2026-12-19 | no | 0.67 | 0.50 | 0.50 |
| orchestrator-workers | claude-opus-5-5 | 2026-12-19 | no | 0.50 | 0.25 | 0.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-12-19 | no | 0.67 | 0.50 | 0.00 |
