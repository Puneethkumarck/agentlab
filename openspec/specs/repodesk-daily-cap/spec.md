# repodesk-daily-cap Specification

## Purpose

How the team Slack agent limits what it spends on models in a day, and what a channel sees when the limit is reached.

## Requirements

### Requirement: Spending is added up per UTC day
The agent SHALL add the cost of every screening and of every model call of an answer to the total of the current UTC day, in Postgres, as soon as the call has ended. The total SHALL survive a restart. While Postgres is away, the agent SHALL keep what it spends and add it once Postgres is back.

#### Scenario: Screening and answer
- **WHEN** a message is screened and then answered
- **THEN** the day's total is the cost of the screening and of every model call of the answer

#### Scenario: Run that fails
- **WHEN** a run fails after a model call that was answered
- **THEN** that call is in the total

### Requirement: The agent stops at the cap
Once the day's total reaches the cap, $20 by default and a setting, the agent SHALL neither screen nor start an answer until the next UTC day. An answer already being written SHALL be finished. Work picked up after a restart SHALL be under the cap too. Reaching the cap SHALL be logged once, with the day and the total.

#### Scenario: Cap reached
- **WHEN** the cap is reached and people write messages with and without a mention
- **THEN** no model is called

#### Scenario: Answer in progress
- **WHEN** the cap is reached while an answer is being written
- **THEN** that answer is posted

#### Scenario: Restart
- **WHEN** the agent restarts on the same UTC day after the cap was reached
- **THEN** it still neither screens nor answers

#### Scenario: Question picked up
- **WHEN** the cap was reached and the agent starts with a question it had not finished
- **THEN** no model is called, and the ⏳ goes

#### Scenario: Next day
- **WHEN** the next UTC day has begun
- **THEN** a mention is answered and a message is screened

#### Scenario: Cap that stops everything
- **WHEN** the setting is zero or less
- **THEN** the agent does not start

### Requirement: Each channel where someone asks gets one notice
After the cap is reached, the first mention in a channel SHALL get one fixed reply in its thread that says that the agent stops until 00:00 UTC. Later mentions in that channel on that day SHALL get nothing. A message without a mention SHALL get no notice, unless the screening that took it for a question reached the cap. A mention without a question SHALL be treated like any other. A question without a mention that is picked up after a restart SHALL get no notice, and its ⏳ SHALL go. A notice Slack refuses SHALL NOT count as given. A restart SHALL NOT bring a second one.

#### Scenario: Two mentions in one channel
- **WHEN** two people mention the agent after the cap was reached
- **THEN** the first gets the notice, the second gets nothing, and both are acknowledged

#### Scenario: Two channels
- **WHEN** people mention the agent in two channels
- **THEN** each channel gets one notice

#### Scenario: Message without a mention
- **WHEN** someone writes without a mention after the cap was reached
- **THEN** nothing appears

#### Scenario: Notice refused
- **WHEN** Slack refuses the notice and someone asks again in that channel
- **THEN** that person gets it

#### Scenario: Cap reached again the next day
- **WHEN** the cap is reached on the next UTC day too
- **THEN** the channel gets one notice for that day
