## ADDED Requirements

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
