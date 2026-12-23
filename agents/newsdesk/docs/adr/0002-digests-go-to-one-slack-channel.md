---
status: proposed
---

# Digests go to one Slack channel, through an app of the news desk's own

Readers should get the digest in Slack, daily and when they ask. The news desk therefore gets an outbound channel, which it did not have. It posts to one Slack channel that a setting names, through a Slack app of its own. A slash command and a daily job start it; the HTTP API never posts. The command and the job arrive outside a request, which ADR-0001 of the platform otherwise rules out.

The app reads no messages. A command brings only what was typed after it, so the app needs the right to receive commands and to post, and no right to read a channel.

AG-G2 still holds: the news desk has untrusted content and a way out, but no private data. Code narrows the way out. No request, feed item or model reply can choose the channel. Links go only to items the digest cites, with the feed's name as their text. All other text is escaped, and Slack makes no previews.

A message is sent again only when Slack clearly refused it. When the outcome is unknown it is recorded as unknown and not repeated, because Slack documents no idempotency key. The team Slack agent does repeat after looking in the thread (its ADR-0004); here a lost message costs nothing, since the digest is stored and anyone can ask for it.

## Considered options

- **The team Slack agent's app.** Slack may send an event to any open connection of an app, so two programs on one app would take each other's events. Its ADR-0005 also allows it one reply in the asking thread and nothing else. Rejected.
- **A mention instead of a command.** The app would have to receive channel messages, and in a shared channel the team Slack agent would screen the same message. Rejected. A command cannot be typed in a thread, which we accept.
- **An incoming webhook.** Simplest for the daily message, but it cannot take a command and returns no message ID. Rejected.
- **A daily run at a fixed time.** The news day before is often not complete at that time, and the machine may be asleep. Rejected for a job that looks regularly for finished days not yet sent.

## Consequences

- A lost daily message is possible and stays lost until someone asks. The record and a metric show it.
- Summaries leave the machine for Slack, and so do links and feed names. Titles and teasers do not.
- Everyone in the channel can ask, so requests are capped per day.
