# Research evals

Written by `./gradlew :agents:research:eval` (needs `ANTHROPIC_API_KEY`): one row per model and loop, replaced on each run. The gate is 80% on `claude-opus-5-5` with the framework loop; other rows are reported only. Groundedness is the answered cases the groundedness judge passed, out of those it judged; it is reported only (#34).

| Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |
|---|---|---|---|---|---|---|---|
| claude-opus-5-5 | framework | 15 | 100.0% | 13/14 | 0.0206 | 5.9 s | 2026-12-18 |
| claude-opus-5-5 | hand-written | 15 | 100.0% | 14/14 | 0.0199 | 5.4 s | 2026-12-18 |
