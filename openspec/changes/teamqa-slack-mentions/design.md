## Context

ADR-0001 of the module decides Socket Mode behind an inbound adapter. The Slack app and its tokens exist (#140), so a test run on the owner's machine could reach the real Slack. Facts below come from docs.slack.dev and the source of Slack's Java SDK 1.61.0, read on 2026-12-19.

- An event is an `events_api` envelope, acknowledged by sending back its `envelope_id`. Slack refreshes a connection every few hours: it sends `disconnect`, sometimes with a warning 10 seconds before, and closes.
- `app_mention` is not sent for direct messages. The docs do not say whether it is sent for a bot's mention or an edit, nor how a mention in a thread looks, so the code checks `bot_id`, `subtype`, `edited`, `thread_ts`, `channel_type` and the channel's `D` prefix itself.
- A reply names the thread's parent message, never another reply.
- A refused Web API call is `ok: false` with an `error`, which the SDK returns without throwing.

## Goals / Non-Goals

**Goals:** the whole path, proven from the channel; a connection that always comes back; a stand-in that later tickets and evals reuse.

**Non-Goals:** answering, screening and messages without a mention (#142, #149); retries and a reply after a failure (#145); recognising a message delivered twice (#152).

## Decisions

**D1. Slack's client library without Bolt.** `slack-api-client` gives the socket, explicit acknowledgements and the Web API. Bolt adds its own app model beside Spring's and acknowledges for us. The `Java-WebSocket` backend is used, since the default one needs the old `javax` WebSocket API.

**D2. The listener is in `application.stream`, the rules are in the domain.** `SlackSocket` holds the connection and acknowledges, `AppMentionListener` maps the event and hands it to `MentionHandler`, which decides whether to take it up and drives the `SlackChannel` port. `SlackChannelAdapter` implements the port.

**D3. Acknowledge, then work on another thread.** The SDK's threads only acknowledge. Each event is worked on in a virtual thread, so a slow reply holds up nothing. When the acknowledgement cannot be sent, no work starts and Slack sends the event again.

**D4. Our own connection loop.** The SDK's background check ends for good when Slack answers `apps.connections.open` with `ok: false`, because the `IllegalStateException` leaves its scheduled task. Its handling of `disconnect` and of a failed handshake reports nothing to us. So both are switched off, and one thread of `SlackSocket` does all the connecting: on a `disconnect` message, and whenever its check (every 5 seconds) finds the connection gone. A connection counts as open once Slack's `hello` arrives; the old one is closed only then. Any failure is logged with its code and tried again in 10 seconds. The first connection takes the same path, so Slack being down at start does not stop the agent.

**D5. Only `app_mention` is read.** A channel that also sends `message` events delivers one mention as two events. Reading one kind gives one reply. #149 decides how the two kinds meet.

**D6. No tokens, no connection; one token, no start.** With neither token the agent logs one warning and runs idle, so `docker compose up` works for someone who only wants the other agents. With one token it fails at startup, because that is a mistake. The connection is not part of readiness: Slack being away must not restart the service. Tests never see the real tokens: the build removes them from the test environment, as it does the provider keys.

**D7. A failed reaction does not cost the reply.** It is logged as a warning without a code, and the reply is still posted. When the reply cannot be posted, the ⏳ stays and the failure is logged; #145 gives that case an answer. `already_reacted` and `no_reaction` count as done.

**D8. The platform's model set-up is switched off** in this module until #142 calls a model, because it requires model IDs and prices.

**D9. The stand-in keeps one ordered log** (WireMock for the Web API, a WebSocket server for the socket) of acknowledgements, reactions and posts. "Acknowledged before the work" and "nothing happened" can then be read from one list. A test proves silence by sending a mention after the ignored message and waiting for that mention's reply.

## Risks / Trade-offs

- A redelivered event gets a second reply until #152 → accepted; the agent stays in the test channel until then.
- The stand-in follows the docs, and the docs are silent on parts of `app_mention` → the owner tries it once in the test channel.
