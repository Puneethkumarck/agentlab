# News desk evals on the development day

Written by `./gradlew :agents:newsdesk:eval --args="development-day"` (needs `ANTHROPIC_API_KEY` and `NEWSDESK_CORPUS_DIR`): one row per variant and model, replaced on each run. The day is 2026-12-19, captured news with the owner's labels: 19 items, 4 of them in scope. The prompts are tuned on this day, so its scores flatter them. It does not say which variant is best; the eval days will (#105).

The columns are those of [`fixture-days-results.md`](fixture-days-results.md). With 4 items in scope, one missed item moves recall by 0.25.

| Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens | Editor pass rate | Rewrites per run | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.0374 | 7.8 s | 7.8 s | 0 | 2348 | - | - | yes | 2026-12-22 |
| chain | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.0478 | 6.8 s | 6.8 s | 0 | 4344 | - | - | yes | 2026-12-22 |
| route | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.0529 | 8.0 s | 8.0 s | 2558 | 5323 | - | - | yes | 2026-12-22 |
| parallel | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.50 | 1/1 | 0.1268 | 13.7 s | 13.7 s | 78984 | 7325 | - | - | yes | 2026-12-22 |
| orchestrator-workers | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.0624 | 5.7 s | 5.7 s | 0 | 7020 | - | - | yes | 2026-12-22 |
| evaluator-optimizer | claude-opus-5-5 | 1/1 | 1.00 | 1.00 | 0.75 | 1/1 | 0.1400 | 31.2 s | 31.2 s | 4803 | 4803 | 1.00 | 1.00 | yes | 2026-12-22 |

| Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
| chain | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| route | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| parallel | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.50 |
| orchestrator-workers | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
| evaluator-optimizer | claude-opus-5-5 | 2026-12-19 | yes | 1.00 | 1.00 | 0.75 |
