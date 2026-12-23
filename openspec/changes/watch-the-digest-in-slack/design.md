# Design

## Context

`platform-slack` already measures the connection (`agentlab.slack.connected`), only when Slack is set up. The alert `agentlab-slack` covers every agent. The team Slack agent's meters are the pattern.

## Decisions

**The time of the last daily message comes from the table** `newsdesk.digest_message`, not from memory, so a restart does not lose it. It is 0 when there was none. The first message somebody requested for one of the last days counts too, since the job then sends nothing for that day. Asking again does not count. A request for an older day does not count: it says nothing about the daily message.

**The alert needs three things:** the last daily message is over 3 days old, Slack was set up for at least 24 of the last 72 hours, and it was already set up 3 days ago. The second keeps a restart after a long pause from firing before the job had time. The third keeps a new installation quiet for its first 3 days. *Alternative:* the age alone. Rejected: it fires at the first start and after every holiday.

**Only `captures/` is mounted,** read-only, not the whole corpus repository. The news desk reads nothing else there, and the repository also holds the owner's labels and Git's own files. A folder that does not exist stops the start, where Docker's short form would silently make an empty one.

**The default folder is this repository's fixture days,** the same files the image holds, so nothing changes without the setting.

**Names of their own:** `NEWSDESK_SLACK_APP_TOKEN` and `NEWSDESK_SLACK_BOT_TOKEN`, beside the team Slack agent's `SLACK_APP_TOKEN` and `SLACK_BOT_TOKEN`. Two programs on one app would take each other's commands.

**A message cut off by a stop is counted as unknown** at the next start, as the record says.

## Risks

- [A second instance starts while the first is sending] → that message is counted as unknown and then as sent. The record ends right; the alert does not use the count.
- [Slack was set up briefly within the last month and is set up again] → the alert may fire after 24 hours instead of 3 days.
- [Nothing leaves Grafana] → the alert shows on the dashboard only, like the others.
- [The machine is on for less than 24 of 72 hours] → no alert. Accepted: then missing days are expected.
