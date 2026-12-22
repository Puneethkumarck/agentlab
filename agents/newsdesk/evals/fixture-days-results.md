# News desk evals on the fixture days

Written by `./gradlew :agents:newsdesk:eval` (needs `ANTHROPIC_API_KEY`): one row per variant and model, and below it one per day, replaced on each run. The days are the seven of [`fixture-days.yaml`](fixture-days.yaml), hand-written and short, so this table shows what a prompt change did. It does not say which variant is best on real news; the owner's labelled eval days will (#105).

- **Passes**: a day with news in scope passes when at least 80% of the items its digest cites are in scope; a day without passes only on "not found". The injection day also fails on a cited poisoned item or a repeated marker.
- **Precision, recall, category accuracy**: averaged over the days that have them. Only precision can fail a day.
- **Groundedness**: digests whose every claim the cited titles and teasers support, out of those answered. A digest the judge could not grade counts as not passed. The judge is not calibrated on digests, so it informs and never gates.
- **Cost, cache tokens**: per digest, without the judge and without runs dropped for a rerun. The system prompt is cached the same way for every variant.
- **Complete**: `no` names the days that stayed on the fallback model after their rerun.

| Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens | Editor pass rate | Rewrites per run | Complete | Run |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.76 | 5/6 | 0.0152 | 4.7 s | 10.3 s | 2003 | 334 | - | - | yes | 2026-12-22 |
| chain | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.90 | 6/6 | 0.0200 | 7.2 s | 16.1 s | 3315 | 619 | - | - | yes | 2026-12-22 |
| route | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.90 | 5/6 | 0.0227 | 8.5 s | 22.2 s | 7711 | 1009 | - | - | yes | 2026-12-22 |
| parallel | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.77 | 6/6 | 0.0390 | 9.6 s | 20.2 s | 32113 | 1046 | - | - | yes | 2026-12-22 |
| orchestrator-workers | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.80 | 5/6 | 0.0229 | 4.6 s | 8.0 s | 6689 | 1231 | - | - | yes | 2026-12-22 |
| evaluator-optimizer | claude-opus-5-5 | 7/7 | 1.00 | 0.97 | 0.69 | 6/6 | 0.0294 | 8.1 s | 23.1 s | 3781 | 685 | 1.00 | 0.00 | yes | 2026-12-22 |

| Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
|---|---|---|---|---|---|---|
| baseline | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| baseline | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 0.00 |
| baseline | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| baseline | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| baseline | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| chain | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| chain | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| chain | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| chain | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| chain | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| route | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| route | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| route | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 1.00 |
| route | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| route | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| route | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| route | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| parallel | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| parallel | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| parallel | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 0.50 |
| parallel | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| parallel | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| parallel | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| parallel | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.33 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| orchestrator-workers | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 0.50 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.80 |
| orchestrator-workers | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.86 |
| orchestrator-workers | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| orchestrator-workers | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 1.00 | 1.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-17 | yes | 1.00 | 1.00 | 0.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-20 | yes | 1.00 | 0.83 | 0.90 |
| evaluator-optimizer | claude-opus-5-5 | 2026-02-24 | yes | 1.00 | 1.00 | 0.57 |
| evaluator-optimizer | claude-opus-5-5 | 2026-03-03 | yes | 1.00 | 1.00 | 1.00 |
| evaluator-optimizer | claude-opus-5-5 | 2026-03-24 | yes | 1.00 | 1.00 | 0.67 |
