# newsdesk-daily-digest Specification

## Purpose

Sends the digest message of each news day to the news channel without being asked, once.

## Requirements

### Requirement: Daily message
A job SHALL send the digest message of the oldest news day that ended within the last 4 days, can be asked for or has too many gaps, has no digest message yet and was not given up. It SHALL send at most one each time it runs, every 30 minutes by default. It SHALL send nothing before 07:00 UTC. The interval, the time and the number of days SHALL be settings.

#### Scenario: Day is ready
- **WHEN** a news day can be asked for and it is past 07:00 UTC
- **THEN** its digest message is in the news channel after the job's next run

#### Scenario: Too early
- **WHEN** it is before 07:00 UTC
- **THEN** nothing is sent and no model is called

#### Scenario: Several days
- **WHEN** the news desk was off for several days
- **THEN** each unsent day of the last 4 is sent, the oldest first, one for each run of the job

#### Scenario: Old days only
- **WHEN** every day in the corpus ended more than 4 days ago
- **THEN** nothing is sent and no model is called

#### Scenario: Partial day
- **WHEN** some feeds of the day have a gap
- **THEN** the message names them

#### Scenario: Day without news in scope
- **WHEN** a complete day has no news in scope
- **THEN** the channel gets one line that says so, once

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
- **WHEN** Slack refused the message and the day was not given up
- **THEN** a later run sends the stored digest without a model call

### Requirement: No daily message without Slack
Without its Slack settings the job SHALL send nothing and call no model.

#### Scenario: Slack is off
- **WHEN** a day is ready and the Slack settings are missing
- **THEN** no message is recorded and no model is called

### Requirement: Day with too many gaps
The job SHALL post one line, once, for a day with too many gaps to be digested.

#### Scenario: Too many gaps
- **WHEN** a recent day has too many gaps
- **THEN** the channel gets one line that says so, once, and no model is called

### Requirement: Looked at again later
A day that is not ready, and a corpus that cannot be read, SHALL lead to no message, no model call and no counted attempt. The job SHALL look at the day again at its next run.

#### Scenario: Day is not ready
- **WHEN** a day is not ready and becomes ready later
- **THEN** nothing is sent before, and its digest message after

#### Scenario: Capture still being written
- **WHEN** the corpus cannot be read for more runs of the job than the limit on attempts, and then can
- **THEN** the day is sent

### Requirement: Limit on attempts
A run without a digest, an unavailable model, a message Slack certainly did not take and any unforeseen failure SHALL each count as an attempt at the news day. After 5 attempts, a setting, the job SHALL give the day up and post one line that says so. When Slack does not take that line either, the day SHALL stay given up. The count SHALL survive a restart.

#### Scenario: Digest keeps failing
- **WHEN** 5 runs for a day end without a digest
- **THEN** the channel gets one line that says so, and the job goes on to the next day

#### Scenario: Slack refuses everything
- **WHEN** Slack refuses the digest message 5 times and the line after it
- **THEN** the job sends nothing more for that day

#### Scenario: Line about too many gaps is refused
- **WHEN** Slack refuses the line about too many gaps 5 times
- **THEN** the job tries that line once more as its last one, without advice to ask for the day

#### Scenario: Asked for after it was given up
- **WHEN** somebody asks for a day that was given up, but can be asked for, with the digest command
- **THEN** its digest is posted

#### Scenario: Digest built with the fallback model
- **WHEN** Slack refused a digest that the fallback model helped to build
- **THEN** the next attempt builds it again
