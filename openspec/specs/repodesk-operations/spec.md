# repodesk-operations Specification

## Purpose

The numbers a person needs to run the team Slack agent: money, connection, waiting time, open work and pictures, without text of messages or IDs.

## Requirements

### Requirement: Spending is a metric
The agent SHALL report what it spent today (UTC) and its daily cap, in US dollars, as gauges. Reading them SHALL change nothing.

#### Scenario: Money spent
- **WHEN** $2.41 are recorded for today and the cap is $5
- **THEN** the gauges show 2.41 and 5

### Requirement: The Slack connection is a metric
With Slack tokens, the agent SHALL report 1 while its last check found the connection working and 0 otherwise. Without tokens it SHALL report nothing.

#### Scenario: Connected and lost
- **WHEN** the agent is connected, loses the connection and connects again
- **THEN** the gauge shows 1, 0 and 1

#### Scenario: No tokens
- **WHEN** the agent starts without Slack tokens
- **THEN** there is no such gauge

### Requirement: The wait for an answer is a metric
The agent SHALL record the time from the message to the posted answer of a run, with buckets. An offer that somebody accepted SHALL NOT be recorded, also when the agent restarts before it answers.

#### Scenario: Answered
- **WHEN** an answer is posted 12 seconds after the message
- **THEN** the timer holds one wait of 12 seconds

### Requirement: Unfinished messages are a metric
The agent SHALL report how many messages are received or being worked on.

#### Scenario: Two open
- **WHEN** two messages are not finished
- **THEN** the gauge shows 2

### Requirement: Pictures are a metric
The agent SHALL count pictures by result, `posted` or `failed`.

#### Scenario: Refused
- **WHEN** Slack refuses a picture
- **THEN** the counter for `failed` increases

### Requirement: Labels hold no IDs
No metric of the agent SHALL have a label with text of a message or the ID of a person, channel, message or run.

#### Scenario: Labels
- **WHEN** the agent's own metrics are read
- **THEN** their only labels are the agent and values from fixed lists
