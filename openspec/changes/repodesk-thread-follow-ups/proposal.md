## Why

People ask follow-ups such as "and if it refuses?". The agent sees only that one message, so it cannot know what "it" is (#144, stories 8 and 25 of #131).

## What Changes

- A mention inside a thread is answered with the thread's earlier messages beside the question, read from Slack again each time and never stored.
- Each message is fenced as untrusted and names its writer: `person 1`, `person 2`, `you` for the agent's own replies, `another app` for other bots. Slack's user IDs do not reach the model.
- A long thread is cut to a size that is a setting. Its first message and the newest ones stay, and the model is told how many are missing.
- New prompt versions tell the model to use the thread only to understand the question, and to look facts up again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: what the model gets beside a question asked in a thread.
- `run-observability`: an agent can keep a part of a message out of the recorded history.

## Impact

- `platform-core`: `PayloadRecorder` leaves out what an agent marks as withheld. Other agents are unchanged.
- `agents/repodesk`: the Slack port and adapter (`conversations.replies`, `auth.test`), the question, the prompts, one setting, the stand-in Slack, README and ERRORS.md.
- The Slack app needs `channels:history` and `groups:history`. The owner's app has both.
- No new dependency. Screening (#149) reuses the thread.
