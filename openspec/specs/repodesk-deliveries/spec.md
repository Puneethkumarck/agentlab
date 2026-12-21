# repodesk-deliveries Specification

## Purpose

What the team Slack agent records about each message Slack sends it, so that none is answered twice and none is lost when the agent stops.

## Requirements

### Requirement: A message is handled once
The agent SHALL save the ID of every message event, the kind of the event included, before it acknowledges it. A message whose ID is already there SHALL be acknowledged and get nothing more.

#### Scenario: Delivered twice
- **WHEN** Slack delivers the same mention twice, one after the other or at once
- **THEN** both are acknowledged, the thread has one reply, and there was one model run

#### Scenario: Screened message delivered twice
- **WHEN** Slack delivers the same message without a mention twice
- **THEN** it is screened once

#### Scenario: Delivered again after a restart
- **WHEN** Slack delivers a message again that the agent answered before it was restarted
- **THEN** it is acknowledged and nothing more appears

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

### Requirement: A reply already posted is not posted again
Before it answers a message it picked up, the agent SHALL look in the thread for a reply of its own that it did not record. When there is one, it SHALL record it and SHALL NOT answer again. A reply to another question in the thread SHALL NOT count, and neither SHALL a picture the agent uploaded.

#### Scenario: Stopped between the reply and its record
- **WHEN** the reply was posted, the agent stopped before it recorded that, and it starts again
- **THEN** the thread still has one reply, no model is called, and the ⏳ goes

#### Scenario: Another question in the thread
- **WHEN** the thread holds the agent's recorded reply to another question
- **THEN** the picked-up question is answered

#### Scenario: Thread unread
- **WHEN** Slack does not show the message or its thread at the pick-up
- **THEN** nothing is posted, and the next start tries again

#### Scenario: Picture of another answer in the thread
- **WHEN** the thread holds the agent's recorded reply to another question and the picture that followed it
- **THEN** the picked-up question is answered

### Requirement: No text is stored
The agent's tables SHALL hold Slack's IDs, kinds, statuses, run IDs, times and amounts of money, and nothing else. The ID of a person SHALL be held only for a 👍 or 👎 that person added (`repodesk-feedback`). No message, reply or failure text SHALL reach Postgres.

#### Scenario: Contents of the table
- **WHEN** a question was answered, one failed, one was offered and one was ignored
- **THEN** no column of any table holds words of the messages or the replies

### Requirement: The database belongs to the agent that needs it
Flyway SHALL create the table from the module's own location, in a schema and with a history table of its own. Access SHALL use jOOQ. An agent without a database SHALL start without one. `docker compose` SHALL start Postgres with the news desk and the team Slack agent and keep its data when the containers are replaced.

#### Scenario: Another owner in the same database
- **WHEN** another set of migrations with its own schema runs in the same database
- **THEN** both sets are applied, each with its own history

#### Scenario: Agents without a database
- **WHEN** the research assistant starts
- **THEN** it needs no database
