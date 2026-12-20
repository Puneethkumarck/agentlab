## MODIFIED Requirements

### Requirement: A mention gets one reply in its thread
When a person mentions the agent in a channel, the agent SHALL add ⏳ to the message, post one reply in its thread, and then remove the ⏳. Once the daily cap is reached, `repodesk-daily-cap` says what a mention gets instead. A mention inside a thread SHALL be answered in that thread. A reaction Slack refuses SHALL NOT stop the reply.

#### Scenario: Mention in a channel
- **WHEN** a person mentions the agent in a channel
- **THEN** the message gets ⏳, then one reply in its thread, and then the ⏳ is gone

#### Scenario: Mention inside a thread
- **WHEN** a person mentions the agent in a reply
- **THEN** the agent's reply is in the same thread, under the parent message

#### Scenario: Reaction refused
- **WHEN** Slack refuses the ⏳
- **THEN** the reply is still posted

#### Scenario: Reply refused
- **WHEN** Slack refuses the reply
- **THEN** the failure is logged with its code, and the next mention is answered
