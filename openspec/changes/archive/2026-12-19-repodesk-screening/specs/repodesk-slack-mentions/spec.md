## MODIFIED Requirements

### Requirement: Other messages get nothing
A direct message (a group one included), an edited message and a message from a bot, the agent included, SHALL be acknowledged and get no reaction and no reply. A message without a mention SHALL be acknowledged and screened (`repodesk-screening`). A mention Slack delivers both as a mention and as a message SHALL get one reply.

#### Scenario: Ignored messages
- **WHEN** one of these messages arrives
- **THEN** nothing appears in the channel

#### Scenario: One mention as two events
- **WHEN** Slack sends a mention as `app_mention` and as `message`
- **THEN** the agent replies once
