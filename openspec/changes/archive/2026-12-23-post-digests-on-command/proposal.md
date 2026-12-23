# Proposal

## Why

The news desk's digest reaches only someone who sends an HTTP request with the right date. Issue #346 (spec #341) lets a person in the news channel type `/digest 2026-02-10` and get the digest posted for everyone there. The main decision is the news desk's ADR-0002, which is proposed: it was made on Claude's recommendation, and the owner has not confirmed it.

## What Changes

- `platform-slack` hands slash commands to an agent, with an acknowledgement that can carry a note for the person who typed it, and can send a private reply to a command's reply address.
- `platform-slack` lets an agent make Slack optional. Such an agent starts with incomplete settings, logs which are missing by the names it uses for them, and stays off. The team Slack agent keeps failing at startup when one token is missing.
- The news desk answers `/digest <date>` in the news channel: a note at once, then the digest message for everyone.
- The news desk records every digest message in a table of its own, before it sends it.
- The threat model, the error codes and the README describe the new way out.

## Capabilities

### New Capabilities

- `newsdesk-digest-messages`: digest messages in the news channel: the command, the message, what is recorded and when a message is sent again.

### Modified Capabilities

- `platform-slack`: commands, private replies and optional Slack.

## Impact

- `platform-slack`: `SlackListener`, `SlackConnection`, `SlackSocket`, `SlackCalls`, `SlackProperties`, and the stand-in Slack of its test fixtures.
- `agents/newsdesk`: a listener, a use case, a port for the news channel and one for the records, a migration, settings and documents.
- Not here: no date, a partial day's feeds and the wording of every ending (#347), the daily message (#348, #349), the local stack and metrics (#350).
- No prompt, variant, eval or recording changes, and no paid call.
