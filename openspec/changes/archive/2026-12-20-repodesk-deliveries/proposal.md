# Team Slack agent: no duplicates, and nothing lost in a restart

## Why

Slack sends an event again when it was not acknowledged, and never again once it was. Today the agent acknowledges first and remembers nothing: a message delivered twice is answered and paid for twice, and a restart loses every question in progress and every open offer (#152, the module's ADR-0002).

## What Changes

- The agent saves each message's Slack ID and status in a Postgres table, then acknowledges it, then works. A second delivery finds the ID and stops.
- When Postgres is down, the event is not acknowledged, so Slack sends it again. The log holds a new code, `AGL-RPD-0205`.
- On start, the agent picks up what it had not finished. It first looks in the thread for a reply it posted and did not record.
- Open offers move from memory to the same table. They survive a restart and still end after 24 hours.
- The shared Postgres set-up arrives: jOOQ, Flyway and the driver in the version catalog, a Postgres container for tests in `platform-test`, and a `postgres` service in `compose.yaml`. #98 reuses it.
- **BREAKING**: the team Slack agent needs a Postgres to start. The other agents do not.

## Capabilities

### New Capabilities

- `repodesk-deliveries`: what the agent records about a message, and how it uses that after a second delivery or a restart.

### Modified Capabilities

- `repodesk-slack-mentions`: an event is recorded before it is acknowledged.
- `repodesk-screening`: an offer survives a restart.
- `local-stack`: the stack has a Postgres, and the team Slack agent waits for it.

## Impact

- `agents/repodesk`: the Slack listener and socket, the channel handlers, a new adapter in `infrastructure.db.delivery`, one migration, settings, README, threat model, `ERRORS.md`, `CONTEXT.md`.
- `platform-test`: `SharedPostgres`. `platform-core` does not change.
- The evals of this agent start a Postgres container, so they need Docker.
- One agent per database: two at once would pick up each other's work.
