# coach-reviews Specification

## Purpose

TBD - created by archiving change schedule-reviews. Update Purpose after archive.

## Requirements

### Requirement: FSRS-7 decides when a question comes back
The scheduler SHALL be a pure function: state, rating and elapsed time in; new state and interval out. It SHALL use the default parameters of `fsrs-rs` 7.0.0 and a wanted retention of 90%. A question SHALL come back after 10 minutes at the earliest and one year at the latest.

#### Scenario: Reference values
- **WHEN** the steps of the reference file are computed one after another
- **THEN** each state is within 0.1% of the value of `fsrs-rs` 7.0.0, and each interval within 0.1% or one second, whichever is more

#### Scenario: Bounds
- **WHEN** the computed interval is shorter than 10 minutes or longer than one year
- **THEN** the question comes back after 10 minutes or one year

### Requirement: Reviews are kept whole
Each review SHALL be stored with its learner, question, number, rating and time, and SHALL never be changed. The state of a question SHALL be computed from its reviews.

#### Scenario: Computed again
- **WHEN** the reviews of a question are read from the store again
- **THEN** its due time is the one that the answer gave

### Requirement: A learner gets the next question
The next question SHALL be the one that has been due longest. When none is due, it SHALL be a new one from a concept whose needed concepts all have a review. When there is none either, the reply SHALL say when the next one is due.

#### Scenario: Due before new
- **WHEN** one question is due and another is new
- **THEN** the due one is asked

#### Scenario: Prerequisites
- **WHEN** no question of a needed concept was reviewed
- **THEN** no question of the concept is asked

#### Scenario: Nothing due
- **WHEN** every question is reviewed and none is due
- **THEN** the reply has no question, and has the time of the next one

#### Scenario: Nothing of the answer
- **WHEN** a question is asked
- **THEN** the reply holds neither its key points nor its hint

### Requirement: An asking is answered once
An answer SHALL name the question and the asking. The reply SHALL say when the question comes back. A second answer to one asking, and an answer to a question that is not to be asked now, SHALL be refused.

#### Scenario: Two answers at once
- **WHEN** two answers to one asking arrive
- **THEN** one is stored, and the other gets a 409 with `AGL-COA-0208`

#### Scenario: Not due
- **WHEN** an answer names the next asking before the question is due
- **THEN** the reply is a 409 with `AGL-COA-0209`

#### Scenario: Rating as a number
- **WHEN** a rating is a number
- **THEN** the reply is a 400 with `AGL-COA-0003`, and nothing is stored

#### Scenario: Forgotten question
- **WHEN** a learner rates a question again after several good reviews
- **THEN** it comes back sooner than after the last good review

### Requirement: Deleting a learner deletes their reviews
Deleting everything about a learner SHALL delete their reviews.

#### Scenario: Deleted learner
- **WHEN** everything about a learner is deleted
- **THEN** the first question of the course is new to them again

#### Scenario: Answer beside the deletion
- **WHEN** an answer and the deletion arrive at once
- **THEN** no review is left that names an earlier one
