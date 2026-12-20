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

### Requirement: Events are acknowledged before the work starts
The agent SHALL acknowledge every event before it does anything in the channel, but a message, the acceptance of an offer, and a 👍 or 👎 only once it is saved (`repodesk-deliveries`, `repodesk-feedback`). When the acknowledgement cannot be sent, the work SHALL start all the same. Work on one message SHALL NOT delay another.

#### Scenario: Order
- **WHEN** a mention arrives
- **THEN** its acknowledgement reaches Slack before the ⏳

#### Scenario: Slow reply
- **WHEN** the reply to one mention is still being posted and a second mention arrives
- **THEN** the second is acknowledged and answered first

#### Scenario: Acknowledgement lost
- **WHEN** the socket closes before the acknowledgement of a saved mention is sent
- **THEN** the mention is answered all the same

### Requirement: Other messages get nothing
A direct message (a group one included), an edited message and a message from a bot, the agent included, SHALL be acknowledged and get no reaction and no reply. A message without a mention SHALL be acknowledged and screened (`repodesk-screening`), until the daily cap is reached (`repodesk-daily-cap`). A mention Slack delivers both as a mention and as a message SHALL get one reply.

#### Scenario: Ignored messages
- **WHEN** one of these messages arrives
- **THEN** nothing appears in the channel

#### Scenario: One mention as two events
- **WHEN** Slack sends a mention as `app_mention` and as `message`
- **THEN** the agent replies once
