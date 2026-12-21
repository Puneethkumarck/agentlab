# repodesk-feedback Specification

## Purpose

How people tell the owner whether an answer of the team Slack agent helped.

## Requirements

### Requirement: A thumb on an answer is saved beside its run
When a person adds 👍 or 👎, in any skin tone, to an answer of the agent, the agent SHALL save it with the answer's run ID before it acknowledges the event. When the person takes it away, the agent SHALL remove it. The same event delivered again SHALL change nothing. A thumb on any other message SHALL NOT be saved. A thumb SHALL change nothing in the channel.

#### Scenario: 👎 added
- **WHEN** a person adds 👎 to an answer
- **THEN** it is saved with the run's ID, and nothing appears in the channel

#### Scenario: 👎 taken away
- **WHEN** the person removes it
- **THEN** it is no longer saved or counted

#### Scenario: Delivered twice
- **WHEN** Slack delivers the same 👍 twice
- **THEN** it counts once

#### Scenario: Not an answer
- **WHEN** a person adds 👍 to a person's message or to the notice about the cap
- **THEN** nothing is saved

#### Scenario: Postgres down
- **WHEN** a person adds 👎 while Postgres is down
- **THEN** the event is not acknowledged

### Requirement: Thumbs are a metric
The agent SHALL report how many 👍 and how many 👎 its answers have, as a gauge with the kind of thumb as its only tag of its own.

#### Scenario: Added and taken away
- **WHEN** two people add 👎 and one of them takes it away
- **THEN** the gauge shows one 👎

### Requirement: One command lists the answers with a 👎
`make disliked` SHALL list every answer that has a 👎, the newest first, with the time of the answer, the number of 👎, a link to the reply in its thread and a link to its trace. It SHALL hold no text of a message and no ID of a person.

#### Scenario: List
- **WHEN** one answer has two 👎 and another has a 👍
- **THEN** the list has one line, with 2, the link to the thread and the link to the trace

#### Scenario: Nothing to list
- **WHEN** no answer has a 👎
- **THEN** the list says so
