## MODIFIED Requirements

### Requirement: No text is stored
The agent's tables SHALL hold Slack's IDs, kinds, statuses, run IDs, times and amounts of money, and nothing else. The ID of a person SHALL be held only for a 👍 or 👎 that person added (`repodesk-feedback`). No message, reply or failure text SHALL reach Postgres.

#### Scenario: Contents of the table
- **WHEN** a question was answered, one failed, one was offered and one was ignored
- **THEN** no column of any table holds words of the messages or the replies

### Requirement: Unfinished work is picked up at the next start
When the agent starts, it SHALL pick up every message that was received or in progress when it stopped, once it is connected to Slack. A mention and a question in progress SHALL be answered, and a message not yet screened SHALL be screened, as far as the daily cap allows (`repodesk-daily-cap`). The text SHALL be read again from Slack. Stopping the agent SHALL NOT post a reply about a failure, nor count as one.

#### Scenario: Stopped in the middle of a question
- **WHEN** the agent stops while the model works on a mention, and starts again
- **THEN** the thread gets one reply, and the ⏳ goes

#### Scenario: Stopped before the screening ended
- **WHEN** the agent stops during a screening and starts again
- **THEN** the message is screened again, and answered when that is the decision

#### Scenario: Accepted offer
- **WHEN** the agent stops while it answers an accepted offer, and starts again
- **THEN** the thread gets one reply, and the message is not screened again

#### Scenario: Deleted meanwhile
- **WHEN** the message is gone at the next start
- **THEN** nothing is posted, and it is not picked up again

#### Scenario: Finished work
- **WHEN** the agent starts and every message was answered, ignored or failed
- **THEN** nothing is posted and no model is called

### Requirement: Nothing is acknowledged that was not saved
When Postgres cannot save the message or the acceptance of an offer, or a 👍 or 👎, the agent SHALL NOT acknowledge the event and SHALL log `AGL-RPD-0205`. An acceptance that cannot be saved because Slack does not tell the agent its own ID SHALL NOT be acknowledged either. The next event SHALL be handled once Postgres is back.

#### Scenario: Postgres down
- **WHEN** a mention arrives while Postgres is down
- **THEN** it is not acknowledged, nothing appears in the channel, and the log holds the code

#### Scenario: Postgres back
- **WHEN** Slack sends that mention again after Postgres is back
- **THEN** it is acknowledged and answered

#### Scenario: Postgres goes away during the work
- **WHEN** Postgres goes away after the acknowledgement
- **THEN** the reply is posted all the same, and the log says that the status was not saved
