## Why

Every agent sends its telemetry to the local Grafana, but nobody can see at a glance how an agent does (#202). There is no dashboard, no alert, health checks fill the trace list, and the history is lost with the container. No p95 can be computed, because the histograms are exported without buckets. Money spent against the cap, the Slack connection, the wait for an answer and failed pictures are not measured.

## What Changes

- One Grafana dashboard for every agent and eleven alert rules, as files that Grafana loads at its start.
- The platform exports buckets for runs, model calls, tools and screenings, and gives each agent its objectives as metrics.
- The platform leaves health checks out of traces and request metrics.
- A tool name that the model made up no longer becomes a metric label.
- The team Slack agent measures its spending, its Slack connection, the wait for an answer, unfinished messages and pictures.
- Grafana's data is kept in a volume.

## Capabilities

### New Capabilities

- `agent-dashboard`: the dashboard, the alert rules and how Grafana gets them
- `repodesk-operations`: the team Slack agent's own operating metrics

### Modified Capabilities

- `run-observability`: buckets, objectives, health checks, labels

## Impact

`platform-core` (telemetry), `agents/repodesk` (meters), `agents/newsdesk` (its objective), `compose.yaml`, a new folder `observability/`, READMEs. No model call and no new library in production.
