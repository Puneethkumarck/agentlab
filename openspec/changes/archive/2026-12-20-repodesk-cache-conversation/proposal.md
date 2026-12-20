## Why

73% of what an answer costs is input that is not cached: each step sends every file and result again at the full price. The daily cap question cost $0.35 on 2026-12-20 for this reason. A cached token costs a twentieth.

## What Changes

- The requests of the team Slack agent also mark the last question and the last tool result for Anthropic's cache.
- The conversation of a run only grows: the reminder for a missing `final_answer`, and the reply it follows, stay in the later requests.
- Each run also records what the cache saved and what it cost extra. The dashboard shows the dollars saved and the cached share as numbers.
- Effort `low` is measured next to `medium` and reported. The setting does not change.

## Capabilities

### New Capabilities

### Modified Capabilities

- `repodesk-answers`: the conversation of a run is cached
- `platform-final-answer`: the reminder stays in the conversation
- `run-observability`: what the cache saves and costs
- `agent-dashboard`: money saved and cached share

## Impact

`platform-core` (answer, run, telemetry), `agents/repodesk` (model options, evals, README), `observability/grafana`. The reminder and the metric reach every agent. Paid runs: at most $3.
