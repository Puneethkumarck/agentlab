# newsdesk-digest-metrics Specification

## Purpose

What the news desk measures about its digest messages, so that a silent failure shows.

## Requirements

### Requirement: Digest messages are counted
The news desk SHALL count digest messages by who started them, the command or the job, and by how they ended: sent, refused or unknown. A message that a stop cut off SHALL be counted as unknown at the next start.

#### Scenario: Daily message
- **WHEN** the job's digest message was sent
- **THEN** the count for the job and sent goes up by one

#### Scenario: Cut off by a stop
- **WHEN** the news desk starts and finds a message that was being sent
- **THEN** the count for its starter and unknown goes up by one

### Requirement: Time of the last daily message
While Slack is set up, the news desk SHALL export when the last daily message was sent, from its records. A requested message SHALL count as one only when it is the first message sent for a news day the job looks at. A restart SHALL NOT change the value.

#### Scenario: After a restart
- **WHEN** the news desk restarts after a daily message
- **THEN** it exports the time of that message

#### Scenario: Request for an old day
- **WHEN** somebody asks for a day that ended longer ago than the job looks back
- **THEN** the value stays as it was

#### Scenario: Asked again
- **WHEN** somebody asks for a recent day that already has its digest message
- **THEN** the value stays as it was

#### Scenario: Never
- **WHEN** no daily message was ever sent
- **THEN** the value is 0
