# Delta: agent-dashboard

## ADDED Requirements

### Requirement: Silence of the news desk
The dashboard SHALL show, in a row of their own, whether the news desk is connected to Slack, the time since its last daily message and its digest messages by who started them and how they ended. An alert SHALL fire when no daily message went out for 3 days while Slack was set up. It SHALL NOT fire because of a restart, nor in the first 3 days with Slack.

#### Scenario: No daily message for 3 days
- **WHEN** Slack was set up all the time and the last daily message is over 3 days old
- **THEN** the alert fires

#### Scenario: Restart after a long pause
- **WHEN** the news desk starts after a week off
- **THEN** the alert does not fire before Slack was set up for 24 hours

#### Scenario: New installation
- **WHEN** Slack was set up a day ago and no message was sent yet
- **THEN** the alert does not fire
