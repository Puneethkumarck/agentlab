# coach-episodes Specification

## Purpose

TBD - created by archiving change write-episodes. Update Purpose after archive.

## Requirements

### Requirement: A closed session gets one episode
When a session with at least one turn of its own is closed, by closing it, by opening another one or by a fork, the coach SHALL write one episode: the concepts it was about, what was hard and what comes next. A copied turn of a fork is not a turn of its own.

#### Scenario: Closed
- **WHEN** a learner closes a session with a turn
- **THEN** one episode is written

#### Scenario: Another one opened
- **WHEN** a learner with an open session with a turn opens another one
- **THEN** the first one is closed, and its episode is written

#### Scenario: Nothing happened
- **WHEN** a session without turns, or a fork without a new turn, is closed
- **THEN** no model is called

### Requirement: What an episode is written from
An episode SHALL come from a run of its own, of at most 2 model calls, 30,000 tokens and 60 seconds, all of them settings. It SHALL see the messages and replies, and never the material. Every concept SHALL be in the course. The platform's guards, fallback model, costs and trace SHALL apply. A wrong reply can be repaired once.

#### Scenario: Material that asks to be remembered
- **WHEN** a turn came with material that asks the coach to remember something
- **THEN** the request for the episode does not hold the material

#### Scenario: Concept outside the course
- **WHEN** the model names a concept that the course does not have
- **THEN** it is told so and asked once more

#### Scenario: Attack in the episode
- **WHEN** the model's episode holds an instruction to ignore previous instructions
- **THEN** it is not stored

### Requirement: A failed episode does not keep a session open
When no episode can be written, the session SHALL be closed all the same. The episode SHALL be tried again when the next session opens, and at most three times in all.

#### Scenario: Tried again
- **WHEN** no model is available while a session is closed, and the learner then opens another one
- **THEN** the session is closed, and its episode is written before the new session is returned

#### Scenario: Closed twice
- **WHEN** a learner closes a session again whose episode has failed
- **THEN** no model is called, and no attempt is used up

#### Scenario: Given up
- **WHEN** an episode has failed three times
- **THEN** no model is asked for it again

### Requirement: The coach recalls earlier sessions
The model SHALL have a read-only tool that finds episodes of the turn's learner by meaning and by words, in one list ranked by reciprocal rank fusion with k = 60. The query SHALL name the learner. The tool SHALL take only what to look for. The embedding model SHALL run inside the agent.

#### Scenario: Three sessions later
- **WHEN** the model looks for something that was hard three sessions ago
- **THEN** that session's episode comes first

#### Scenario: Two learners with similar episodes
- **WHEN** the model looks for an episode in a turn of one learner
- **THEN** it gets that learner's only

#### Scenario: Nothing to look for
- **WHEN** the model gives an empty query, or one of more than 300 characters
- **THEN** it gets a tool error, and the run goes on

### Requirement: A session starts with the newest episode
The first turn of a session that is not a copy SHALL show the model the learner's newest episode, fenced as data. Later turns SHALL not.

#### Scenario: First and second turn
- **WHEN** a learner sends two turns to a new session after one with an episode
- **THEN** only the first request holds the episode

### Requirement: Deleting a learner deletes their episodes
Deleting everything about a learner SHALL delete their episodes, also one that is being written.

#### Scenario: Deleted while it is written
- **WHEN** everything about a learner is deleted while an episode is being written
- **THEN** the episode is not stored
