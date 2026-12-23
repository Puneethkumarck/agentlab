# Design

## Context

The digest use case (`DigestHandler`) already gives the stored digest, checkpoints and one run per request. `platform-slack` holds the connection and the calls, but hands on events only.

Read in Slack's documentation on 2026-12-23:

| Question | Answer |
| --- | --- |
| How long and how often a command's reply address works | "up to 5 times within 30 minutes of receiving the payload" ([handling user interaction](https://docs.slack.dev/interactivity/handling-user-interaction/)); private by default |
| The scope for commands | `commands`: "enables shortcuts and slash commands" ([scope](https://docs.slack.dev/reference/scopes/commands/)) |
| The channel's ID from a private channel | **Not stated.** The owner's trial (#352) has to show it. The comparison fails closed: any other value posts nothing |
| The time to acknowledge over Socket Mode | **Not stated there**; 3 seconds for commands over HTTP. We acknowledge before any work |
| Whether `plain_text` shows `&lt;` as `<` | **Not stated.** At worst a summary shows `&amp;`. Part of the trial |
| A limit on the size of all blocks together | **Not stated**; there is an error `msg_blocks_too_long`. Part of the trial |

## Decisions

**Commands are a second default method of `SlackListener`.** The acknowledgement takes the note's text, so the note uses none of the five replies. The command carries its name, text, channel and reply address, and not who typed it. *Alternative:* a separate listener type. Rejected, since one connection serves both.

**An agent can make Slack optional** with `application.slack.optional`. Missing settings are then logged, the agent's own included, and no connection opens. `application.slack.variable-prefix` puts the agent's prefix in front of the names, since the news desk reads `NEWSDESK_SLACK_APP_TOKEN` and `NEWSDESK_SLACK_BOT_TOKEN`. With the names of the team Slack agent it could connect on that agent's app and take its events.

**The layout sets the bounds of a message.** Nothing in code bounds a summary, a story's citations or a link, and no prompt may change here. A message is a header, then for each story one section with category and topics, one with the summary and at most two with links, then one line for stories not shown. That is at most 42 of Slack's 50 blocks. Each section holds at most 3,000 characters. A longer summary is cut and ends in "…". Links that do not fit in two sections are counted ("and 7 more"), and an address too long for a section is named without a link. Real stories cite a handful of items.

**The summary is `plain_text`,** so that no asterisk or underscore in it formats anything, and is escaped as well. Links are `mrkdwn`; `|`, `<` and `>` in an address are percent-encoded, since a `|` would let a feed write the link's text.

**The outcome of posting is a value, not an exception:** sent, refused or unknown. Only a rate limit is tried again (`retriedWhenNotTaken`). A failure nobody foresaw counts as unknown, since the message may have gone out.

**One row per message, without a unique key on the news day.** The same day may be requested often. The row is written as `SENDING` just before the message goes out. At every start, with or without Slack, each row still `SENDING` becomes `UNKNOWN`. The attempts are the times the message went out, repeats after a rate limit included. #348 adds what the daily message needs.

**A command whose acknowledgement fails starts nothing.** The person sees an error from Slack and types it again; building anyway would post twice.

## Risks

- [Slack refuses ten very long stories as too big altogether] → the person is told, the record says refused, and the digest stays stored.
- [The machine stops between the message and its record] → recorded as unknown and not repeated.
- [Two copies of the news desk run] → one may mark the other's message unknown while it is being sent; the other then records its own outcome over it.
