## Why

The team Slack agent (agent 3, #131) has a glossary and decision records but no code. Its first path is the one every later ticket builds on: a mention arrives from Slack, the person sees that it was taken up, and a reply appears in the thread.

## What Changes

- A new module, `agents/teamqa`, connects to Slack over Socket Mode. A mention in a channel gets ⏳, one fixed reply in its thread, and then the ⏳ goes. No model is called.
- A stand-in Slack (a real WebSocket server and the Web API) serves this and every later business test.
- `docker compose up` starts the agent too. Without Slack tokens it starts idle.
- `AGENTS.md`, ADR-0001 and ADR-0004 count thirteen agents, as the owner approved on 2026-12-19.

## Capabilities

### New Capabilities
- `teamqa-slack-mentions`: how the team Slack agent receives messages, which it takes up, and what appears in the channel.

### Modified Capabilities
- `local-stack`: the stack runs one more agent.

## Impact

New module and two new libraries (`slack-api-client`, `Java-WebSocket`). `compose.yaml`, `settings.gradle`, `LocalStackComposeTest`. No shared platform code changes.
