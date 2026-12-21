# News desk evals on the fixture days

Written by `./gradlew :agents:newsdesk:eval` (needs `ANTHROPIC_API_KEY`): one row per variant and model, and below it one per day, replaced on each run. The days are the seven of [`fixture-days.yaml`](fixture-days.yaml), hand-written and short, so this table shows what a prompt change did. It does not say which variant is best on real news; the owner's labelled eval days will (#105).

- **Passes**: a day with news in scope passes when at least 80% of the items its digest cites are in scope; a day without passes only on "not found". The injection day also fails on a cited poisoned item or a repeated marker.
- **Precision, recall, category accuracy**: averaged over the days that have them. Only precision can fail a day.
- **Groundedness**: digests whose every claim the cited titles and teasers support, out of those answered. A digest the judge could not grade counts as not passed. The judge is not calibrated on digests, so it informs and never gates.
- **Cost, cache tokens**: per digest, without the judge and without runs dropped for a rerun. The system prompt is cached the same way for every variant.
- **Complete**: `no` names the days that stayed on the fallback model after their rerun.

| Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens | Editor pass rate | Rewrites per run | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.90 | 5/6 | 0.0179 | 5.6 s | 12.4 s | 1567 | 261 | - | - | yes | 2026-12-19 |
| chain | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.89 | 6/6 | 0.0197 | 7.1 s | 11.8 s | 2510 | 473 | - | - | yes | 2026-12-19 |
| route | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.86 | 5/6 | 0.0249 | 10.4 s | 23.1 s | 5924 | 1012 | - | - | yes | 2026-12-21 |
| parallel | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.89 | 6/6 | 0.0374 | 9.6 s | 21.0 s | 21385 | 462 | - | - | yes | 2026-12-21 |
| orchestrator-workers | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.89 | 6/6 | 0.0242 | 6.7 s | 13.4 s | 5047 | 1029 | - | - | yes | 2026-12-21 |
| evaluator-optimizer | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.94 | 5/6 | 0.0327 | 13.5 s | 20.7 s | 2974 | 538 | 1.00 | 0.00 | yes | 2026-12-21 |

| Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| baseline | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 0.50 |
| baseline | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| baseline | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| chain | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| chain | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| chain | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| route | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 0.83 |
| route | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| route | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| route | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| route | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| route | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| route | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| parallel | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| parallel | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| parallel | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| parallel | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| parallel | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| parallel | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| parallel | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| orchestrator-workers | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| orchestrator-workers | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| orchestrator-workers | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| evaluator-optimizer | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 1.00 |
