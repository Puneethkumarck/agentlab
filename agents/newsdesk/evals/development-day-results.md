# News desk evals on the development day

Written by `./gradlew :agents:newsdesk:eval --args="development-day"` (needs `ANTHROPIC_API_KEY` and `NEWSDESK_CORPUS_DIR`): one row per variant and model, replaced on each run. The day is 2026-12-19, captured news with the owner's labels: 19 items, 4 of them in scope. The prompts are tuned on this day, so its scores flatter them. It does not say which variant is best; the eval days will (#105).

The columns are those of [`fixture-days-results.md`](fixture-days-results.md). With 4 items in scope, one missed item moves recall by 0.25.

| Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens | Editor pass rate | Rewrites per run | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.0381 | 8.0 s | 8.0 s | 0 | 2528 | - | - | yes | 2026-12-22 |
| chain | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.0454 | 7.9 s | 7.9 s | 1018 | 3697 | - | - | yes | 2026-12-22 |
| route | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.0574 | 9.2 s | 9.2 s | 2749 | 5863 | - | - | yes | 2026-12-22 |
| parallel | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.1329 | 13.5 s | 13.5 s | 89096 | 8280 | - | - | yes | 2026-12-22 |
| orchestrator-workers | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.0665 | 7.5 s | 7.5 s | 0 | 7751 | - | - | yes | 2026-12-22 |
| evaluator-optimizer | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.0717 | 11.5 s | 11.5 s | 0 | 5174 | 1.00 | 0.00 | yes | 2026-12-22 |

| Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
| chain | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| route | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| parallel | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| orchestrator-workers | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
| evaluator-optimizer | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
