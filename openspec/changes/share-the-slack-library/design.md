# Design

## Context

See proposal.md for the reason. Today the connection sits in the team Slack agent's `application.stream`, the calls and the escaping in its `infrastructure.client.slack`, and two exceptions in its `domain.exceptions`. Three things tie them to that agent:

- `SlackSocket` knows its event listener, its unfinished deliveries, its work gate and its error code.
- `SlackCalls` throws the agent's domain exceptions, which domain classes catch. The shared rules let a domain use only the platform's `run` package, so a domain cannot catch a library's exception.
- `StandInSlack` uses one constant from the agent's fixtures.

## Goals / Non-Goals

**Goals:** one copy of the shared code, and no change in what the team Slack agent does.

**Non-Goals:** receiving slash commands, which #346 adds with its first user. A shared idea of a message, thread or reply: each agent has its own.

## Decisions

**A module of its own, `platform-slack`, package `com.agentlab.platform.slack`.** In `platform-core` even as `compileOnly`, the way database code is, every reader of the core would meet Slack, and the stand-in would join its fixtures. The module does not depend on `platform-core`, since it needs nothing from it.

**The agent implements one interface, `SlackListener`:** an event with its acknowledgement, and default methods for starting, connected, stopping and stopped. The team Slack agent reads its unfinished deliveries on starting, picks them up once on the first connection, closes its gate on stopping and stops its work threads on stopped, the order of today. *Alternative:* Spring application events. Rejected, since the order and the acknowledgement would be harder to see.

**The library has its own two exceptions; the agent translates them at its port.** `SlackChannelAdapter` keeps working with the library's exceptions inside, where it looks in the thread before another try, and turns them into the agent's domain exceptions as they leave a port method. *Alternatives:* a factory of exceptions passed to `SlackCalls`, which mixes the agent's types into the retry policy; letting domains use the package, which weakens a shared rule for one case.

**"Not taken" is a property of the passing failure.** True for HTTP 429, `ratelimited` and `rate_limited`; false for everything else that passes, a connection that could not be opened included, because the client does not tell it apart safely. The retry that respects it is a second method beside today's.

**Beans come from an auto-configuration,** as in `platform-core`: settings, client, calls, and, when the agent has a `SlackListener`, the connection and its metric. The settings keep the prefix `application.slack` and their names; the values stay in the agent's `application.yml`. The code for a failed connection is a property of the listener. The metric keeps the name `agentlab.slack.connected`, which the dashboard and an alert read.

**Tests move with their code.** The library's integration tests use the stand-in Slack. The stand-in's own test moves too, and the constant it borrows becomes its own.

**The library holds a default for every setting:** an agent that sets nothing starts without Slack, and sets only what differs.

## Risks / Trade-offs

- [A changed order at start or stop loses an event] → the restart, reconnect and failure tests of the team Slack agent run unchanged except for imports.
- [An exception of the library slips past the adapter untranslated, and an event is logged with the wrong code] → a test for each port method with a refusal and with a server error.
- [Frozen test-shape violations name moved classes] → move their lines in the store by hand; add none.
- [Slack's client reaches other agents] → `slackOnlyThroughItsLibrary` in the fast gate: a module gets the client only when it asks for `platform-slack` itself.
