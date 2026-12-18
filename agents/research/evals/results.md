# Research evals

Written by `./gradlew :agents:research:eval` (needs `ANTHROPIC_API_KEY`): one row per model and loop, replaced on each run. The gate is 80% on `claude-opus-5-5` with the framework loop; other rows are reported only.

| Model | Loop | Cases | Pass rate | Cost per task (USD) | p95 latency | Run |
|---|---|---|---|---|---|---|
| claude-opus-5-5 | framework | 15 | 100.0% | 0.0140 | 4.5 s | 2026-12-18 |
| claude-opus-5-5 | hand-written | 15 | 93.3% | 0.0136 | 5.0 s | 2026-12-18 |
