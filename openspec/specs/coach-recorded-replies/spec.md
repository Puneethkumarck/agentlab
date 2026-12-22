# coach-recorded-replies Specification

## Purpose

TBD - created by archiving change coach-recorded-replies. Update Purpose after archive.

## Requirements

### Requirement: Study coach recording task
The study coach SHALL have a key-gated `recordModelReplies` task that records with the real model over the made-up course: a turn that reads a concept, a remembered fact with its check, a compaction, an episode that the next session starts with, a graded answer, and material with an instruction in it. One scenario or more SHALL be selectable by name. Neither gate SHALL run the task, and the fast gate SHALL compile it.

#### Scenario: No key
- **WHEN** the task is invoked without `ANTHROPIC_API_KEY`
- **THEN** it is skipped with a message

#### Scenario: Unknown name
- **WHEN** a scenario is named that does not exist
- **THEN** the task fails naming the scenarios there are, before any model call

### Requirement: A recording run stops at its cap
The recorder SHALL ask the model nothing more once the run has cost more than the cap in the scenario file, which is 1 USD.

#### Scenario: Cap reached
- **WHEN** the scenarios so far have cost more than the cap
- **THEN** the others are not recorded, and the task fails naming them

### Requirement: Only a good run is recorded
The recorder SHALL write a recording only when every step of the scenario meets its expectations, every session with a turn has left an episode, each message has exactly one final answer, no call was a reminder or a repair, every reply comes from the pinned model, and no reply holds account data. Otherwise it SHALL keep the earlier recording, go on with the other scenarios, and fail the task naming those it did not record.

#### Scenario: Outcome missed
- **WHEN** a scenario ends with another outcome than it expects
- **THEN** its earlier recording is unchanged, the other scenarios are recorded, and the task fails naming it

#### Scenario: Final answer sent back
- **WHEN** the coach had to ask for a second final answer to one message
- **THEN** nothing is recorded for the scenario

### Requirement: Business tests replay the recordings
A business test SHALL play every scenario against its recording and apply the same checks. A replay with more or fewer model requests than recorded SHALL fail. A unit test SHALL fail when a scenario has no recording or a recording has no scenario, when a recording holds account data, or when it was made with other messages than the scenario has now. Stop and fault paths SHALL stay scripted.

#### Scenario: Recordings replayed
- **WHEN** the replies that the recorder wrote are replayed
- **THEN** every scenario meets its expectations, with as many model requests as were recorded

#### Scenario: Scenario changed afterwards
- **WHEN** a scenario's message changes and its recording does not
- **THEN** a unit test fails naming the scenario
