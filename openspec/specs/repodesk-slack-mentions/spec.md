# repodesk-slack-mentions Specification

## Purpose

How the team Slack agent receives messages over Socket Mode, which of them it takes up, and what people see in the channel.

## Requirements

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

### Requirement: The agent reconnects
When Slack asks for a new connection or closes the socket, the agent SHALL connect again and answer mentions sent after that. A failed attempt SHALL be logged with its code and repeated, however Slack refuses it. Slack being away at start SHALL NOT stop the agent from starting.

#### Scenario: Slack refreshes the connection
- **WHEN** Slack sends `disconnect`
- **THEN** the agent opens a new connection, and the next mention is answered

#### Scenario: Socket closed without notice
- **WHEN** the socket closes
- **THEN** the agent opens a new connection, and the next mention is answered

#### Scenario: New socket fails
- **WHEN** Slack accepts the request for a connection but the new socket cannot be opened
- **THEN** the failure is logged with its code, and the agent tries again

#### Scenario: Slack away at start
- **WHEN** the agent starts with both tokens while Slack cannot be reached
- **THEN** it reports ready and keeps trying

#### Scenario: Reconnect refused
- **WHEN** the socket closes and Slack refuses the next attempt to open a connection
- **THEN** the agent tries again, and the next mention is answered

### Requirement: Tokens come from the environment and stay out of the logs
The app-level and bot tokens SHALL come from `SLACK_APP_TOKEN` and `SLACK_BOT_TOKEN`. No log line SHALL hold a token, at debug level too. Without both tokens the agent SHALL start, report ready, and log that it is not connected. With only one it SHALL fail at startup, naming the missing one. No test SHALL see the real tokens.

#### Scenario: Debug logging
- **WHEN** the agent logs at debug level through a refused call and an answered mention
- **THEN** neither token is in the output

#### Scenario: No tokens
- **WHEN** the agent starts without tokens
- **THEN** it reports ready and opens no connection

#### Scenario: One token
- **WHEN** only one token is set
- **THEN** startup fails with a message that names the other variable and shows no token

### Requirement: Error codes
The agent's error codes SHALL start with `AGL-RPD` and be listed in the module's `ERRORS.md`.

#### Scenario: Codes documented
- **WHEN** the module's error codes are compared with `ERRORS.md`
- **THEN** both hold the same codes

### Requirement: A passing Slack failure does not lose the reply
When Slack cannot be reached, answers with a server error or limits the rate, the agent SHALL try reading the thread, posting the reply and removing the ⏳ up to two more times, and SHALL wait as long as Slack asks, up to 30 seconds. The ⏳ SHALL be added with one try. The agent SHALL NOT post a reply again that is already in the thread.

#### Scenario: Slack is back on the next try
- **WHEN** posting the reply fails and the next try works
- **THEN** the thread has one reply and the ⏳ is gone

#### Scenario: Posted, but the answer was lost
- **WHEN** Slack posts the reply and the call fails all the same
- **THEN** the thread has one reply

#### Scenario: The agent cannot see whether it posted
- **WHEN** posting fails and Slack then refuses to show the thread
- **THEN** the agent does not post again, the ⏳ stays, and the log holds the code

#### Scenario: Rate limit
- **WHEN** Slack answers 429 with `Retry-After`
- **THEN** the agent waits that long before the next try

#### Scenario: Slack stays away
- **WHEN** every try fails
- **THEN** the failure is logged with its code, and the next mention is answered

### Requirement: A picture follows the answer in the same thread
After an answer with a diagram is posted and recorded, the agent SHALL upload the picture to the thread of the question, and nowhere else, with a text description that names every arrow. It SHALL try this once. When the drawing or the upload fails, the answer SHALL stay as it is, and the log SHALL hold a warning without any text of the answer.

#### Scenario: Upload
- **WHEN** an answer with a diagram is posted
- **THEN** one PNG with its description follows in the same thread

#### Scenario: Upload fails
- **WHEN** Slack refuses the upload, such as with `missing_scope`
- **THEN** the answer is in the thread, the ⏳ is gone, and the delivery counts as answered

#### Scenario: Answer not posted
- **WHEN** the answer itself cannot be posted
- **THEN** no picture is uploaded
