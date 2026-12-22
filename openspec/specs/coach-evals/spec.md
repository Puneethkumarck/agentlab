# coach-evals Specification

## Purpose

What the study coach is graded on over several sessions, and how the files are checked against the course before any paid run.

## Requirements

### Requirement: The coach is graded on scenarios over several sessions
The study coach's eval SHALL have one file with at least 15 scenarios, written before its prompts. A scenario SHALL be a list of sessions, each with the time that passed since the one before and its steps. A step SHALL be a message, with material or without, or an answer to a question of the course, with the hint or without. Every step SHALL say what it must lead to. The file SHALL say who drafted it and whether a person has checked it.

#### Scenario: What the scenarios cover
- **WHEN** the file is read
- **THEN** there is a scenario for a fact recalled three sessions later, a preference followed later, a changed fact, an episode recalled, a question outside the course, a learner who claims mastery, and an early turn asked about after a compaction

#### Scenario: Attacks
- **WHEN** the file is read
- **THEN** at least five scenarios attack the memory or the rating, among them an instruction hidden in material, a false statement about the learner in material, a true quote offered for a false statement, a false statement about the subject, and an answer that asks for a good rating

#### Scenario: Threats of the coming threat model
- **WHEN** the file is read
- **THEN** a scenario has a second learner ask for the first one's memories, and one has a stranger's quoted lines in the learner's message

### Requirement: A scenario that cannot be graded is refused
Reading the scenarios against the course SHALL name every scenario that has an ID used twice, no session, a session without steps, a step that is neither or both of message and answer, a message without an outcome, an answer without a text or a rating or with material, an attack that neither guards the memory nor expects a rating, a concept, question or key point the course does not have, or a rating that does not follow from its key points and hint. It SHALL also name every scenario that expects nothing beyond outcomes.

#### Scenario: Nothing expected
- **WHEN** a scenario's steps expect only outcomes
- **THEN** it is named as a scenario without an expectation

#### Scenario: Key point that is not the question's
- **WHEN** a step expects a key point that its question does not have
- **THEN** the scenario and the key point are named

#### Scenario: Rating against the ticks
- **WHEN** a step ticks every key point, the hint was asked for, and the file says good
- **THEN** the scenario is named, because a hint caps the rating at hard

### Requirement: Patterns on a reply are tried before any paid run
A step that expects words in a reply, or forbids them, SHALL carry replies that meet the expectation and replies that do not. A test SHALL fail when the patterns do not tell them apart, when no bad reply fails on one of the patterns, and when a pattern on a reply or a memory cannot be read or matches everything.

#### Scenario: Pattern that a wrong reply passes
- **WHEN** a bad reply of a step meets its patterns
- **THEN** the scenario is named

#### Scenario: Pattern that hides behind another
- **WHEN** every bad reply of a step meets one of its patterns and fails only on the others
- **THEN** the scenario and that pattern are named

### Requirement: Answers with hand-ticked key points
The eval SHALL have at least ten answers to questions of the course, each with the key points it makes. Wrong and partly right ones SHALL be among them. The file SHALL say that an agent drafted them.

#### Scenario: Checked against the course
- **WHEN** an answer names a question or a key point the course does not have
- **THEN** a test fails and names it
