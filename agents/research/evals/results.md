# Research evals

Written by `./gradlew :agents:research:eval` (needs `ANTHROPIC_API_KEY`): one row per model and loop, replaced on each run. The gate is 80% on `claude-opus-5-5` with the framework loop; other rows are reported only.

| Model | Loop | Cases | Pass rate | Cost per task (USD) | p95 latency | Run |
|---|---|---|---|---|---|---|
| claude-opus-5-5 | framework | 15 | 100.0% | 0.0310 | 5.8 s | 2026-12-17 |
| claude-opus-5-5 | hand-written | 15 | 100.0% | 0.0310 | 7.3 s | 2026-12-17 |
