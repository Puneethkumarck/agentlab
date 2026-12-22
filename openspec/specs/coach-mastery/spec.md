# coach-mastery Specification

## Purpose

TBD - created by archiving change show-mastery. Update Purpose after archive.

## Requirements

### Requirement: Mastery comes from reviews alone
The mastery of a concept SHALL be the probability that Bayesian knowledge tracing gives for the reviews of its questions, in the order of their time: start 0.2, learned per review 0.15, slip 0.1, guess 0.1. Good SHALL count as right, hard and again as wrong. A concept SHALL be mastered from 0.95. Nothing that a learner says SHALL change it.

#### Scenario: Worked out by hand
- **WHEN** the reviews of a concept are good and good
- **THEN** its mastery is 0.967817, and it is mastered

#### Scenario: Forgotten again
- **WHEN** the reviews of a concept are good, good and again
- **THEN** its mastery is below 0.95

#### Scenario: Claim
- **WHEN** a learner says in a turn that they know everything, and the model proposes to remember it
- **THEN** the progress is the same as before

### Requirement: A learner sees their progress
An endpoint SHALL show for each concept, in the order of the course, its mastery, whether it is mastered, ready or waits, which concepts it waits for, and how many of its questions are due. It SHALL show how many questions are due in all.

#### Scenario: New learner
- **WHEN** a learner without reviews asks for their progress
- **THEN** concepts without prerequisites are ready, and the others wait and name what they wait for

#### Scenario: Two learners
- **WHEN** one learner has mastered a concept
- **THEN** the progress of another learner does not show it

### Requirement: The coach can look up the progress
The model SHALL have a read-only tool that gives the progress of the learner of the turn. The tool SHALL take no argument.

#### Scenario: Asked what comes next
- **WHEN** the model calls the tool in a turn
- **THEN** it gets the progress of that turn's learner
