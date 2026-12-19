# Slack messages arrive as events, over Socket Mode

ADR-0001 says each agent is one synchronous service, with no listener and no event. The team Slack agent cannot be one: people write in a channel, and nobody is waiting on a request. So this agent is started by Slack events. It acknowledges each event at once and posts its answer in the thread later. The exception covers this agent's inbound side only; there is still no broker, outbox or event between our own services.

The events come over Socket Mode: the agent opens a WebSocket to Slack, so it needs no public address and runs unchanged on a laptop or in docker compose. Slack recommends it for local development, and calls it reliable for an app that keeps its connection maintained and is not listed in the Marketplace. The connection sits behind an inbound adapter, so moving to HTTP later replaces that adapter alone.

## Considered options

- **Events over HTTP.** The usual choice for a hosted service, and stateless, so it scales better. Rejected for now: it needs a public endpoint we do not have, and a signature check on every call. It is required if the app is ever listed in the Marketplace.

## Consequences

- Slack closes the connection from time to time, so the agent has to reconnect.
- With either transport Slack sends an event again when it was not acknowledged, so the same message can arrive twice.
