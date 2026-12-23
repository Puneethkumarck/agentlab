# newsdesk-daily-digest Specification

## Purpose

Sends the digest message of each news day to the news channel without being asked, once.

## Requirements

### Requirement: Daily message
A job SHALL send the digest message of the oldest news day that ended within the last 4 days, can be asked for and has no digest message yet. It SHALL send at most one each time it runs, every 30 minutes by default. It SHALL send nothing before 07:00 UTC. The interval, the time and the number of days SHALL be settings.

#### Scenario: Day is ready
- **WHEN** a news day can be asked for and it is past 07:00 UTC
- **THEN** its digest message is in the news channel after the job's next run

#### Scenario: Too early
- **WHEN** it is before 07:00 UTC
- **THEN** nothing is sent and no model is called

#### Scenario: Several days
- **WHEN** two days have no digest message yet
- **THEN** the older one is sent first, and the other one by the next run

#### Scenario: Old days only
- **WHEN** every day in the corpus ended more than 4 days ago
- **THEN** nothing is sent and no model is called

### Requirement: Once by itself
The job SHALL NOT send a news day that has a digest message that is being sent, was sent or has an unknown outcome, whoever started it. This SHALL hold after a restart, after a crash while sending, and with two instances running. A message Slack certainly did not take SHALL NOT count.

#### Scenario: Restart
- **WHEN** the news desk restarts after it sent a day
- **THEN** the day is not sent again

#### Scenario: Crash while sending
- **WHEN** the news desk stopped between the record and the message
- **THEN** the day is not sent again

#### Scenario: Two instances
- **WHEN** two instances run on one database
- **THEN** the day is sent once

#### Scenario: Already requested
- **WHEN** somebody got the day's digest message with the digest command
- **THEN** the job does not send it

#### Scenario: Refused by Slack
- **WHEN** Slack refused the message
- **THEN** a later run sends the stored digest without a model call

### Requirement: No daily message without Slack
Without its Slack settings the job SHALL send nothing and call no model.

#### Scenario: Slack is off
- **WHEN** a day is ready and the Slack settings are missing
- **THEN** no message is recorded and no model is called
