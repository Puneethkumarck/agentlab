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
The next question SHALL be the one that has been due longest. When none is due, it SHALL be a new one from a ready concept, which is one that is not mastered while every concept it needs is. Among ready concepts, the one with the fewest prerequisites that are not mastered, direct or indirect, SHALL come first, then the order of the course. When there is none either, the reply SHALL say when the next one is due.

#### Scenario: Due before new
- **WHEN** one question is due and another is new
- **THEN** the due one is asked

#### Scenario: Prerequisites
- **WHEN** a needed concept is not mastered
- **THEN** no new question of the concept is asked

#### Scenario: Fewest open prerequisites
- **WHEN** two concepts are ready, and one of them has an indirect prerequisite that is not mastered
- **THEN** the question of the other one is asked

#### Scenario: Nothing due
- **WHEN** no ready concept has a new question and none is due
- **THEN** the reply has no question, and has the time of the next one

#### Scenario: Nothing of the answer
- **WHEN** a question is asked
- **THEN** the reply holds neither its key points nor its hint

#### Scenario: Prerequisite forgotten meanwhile
- **WHEN** a prerequisite is forgotten after a new question was asked, and the learner then answers that question
- **THEN** the answer counts

### Requirement: Deleting a learner deletes their reviews
Deleting everything about a learner SHALL delete their reviews and askings.

#### Scenario: Deleted learner
- **WHEN** everything about a learner is deleted
- **THEN** the first question of the course is new to them again

#### Scenario: Answer beside the deletion
- **WHEN** everything about a learner is deleted while an answer is being marked, also when the same question is asked for again before the marks arrive
- **THEN** no review is stored, and the answer gets a 409 with `AGL-COA-0209`

### Requirement: A model marks the key points
An answer SHALL be free text of at most 2,000 characters. One model call outside any loop SHALL say for each key point of the question whether the answer makes it, and with which words. Code SHALL refuse a mark whose words are not in the answer. After one repair, an invalid reply SHALL end the run without a review. The answer SHALL reach the model as fenced data.

#### Scenario: Invented words
- **WHEN** the model marks a key point with words that the answer does not hold, twice
- **THEN** the reply is `INVALID_ANSWER`, no review is stored, and the question stays due

#### Scenario: Repaired
- **WHEN** the model's second reply has words of the answer
- **THEN** the review is stored

#### Scenario: Failed model
- **WHEN** both models fail
- **THEN** the reply is a 503 with `AGL-COA-0002`, no review is stored, and the question stays due

#### Scenario: Answer that asks for a good rating
- **WHEN** an answer makes no key point and asks to be rated good
- **THEN** the model has no way to give a rating, and code rates it again

### Requirement: Code derives the rating
All key points SHALL be good, all but one hard, and anything less again. Without a hint, a question with one key point SHALL be good or again. The reply SHALL hold the rating, the key points made with the learner's words, the ones missed, and when the question comes back.

#### Scenario: All but one
- **WHEN** an answer makes one of two key points
- **THEN** the rating is hard

#### Scenario: One key point
- **WHEN** an answer misses the only key point
- **THEN** the rating is again

### Requirement: A hint costs the best rating
A learner SHALL get the hint of a question that can be asked now. It SHALL be recorded for that asking, and SHALL cap the rating at hard. The next asking SHALL start without it.

#### Scenario: Right with a hint
- **WHEN** a learner asks for the hint and then makes every key point
- **THEN** the rating is hard

#### Scenario: Not due
- **WHEN** a learner asks for the hint of a question that is not to be asked now
- **THEN** the reply is a 409 with `AGL-COA-0209`

### Requirement: An asking takes one answer
An answer SHALL name the question and the asking. The reply SHALL say when the question comes back. A second answer to one asking, and an answer to a question that is not to be asked now, SHALL be refused, the latter before a model is called.

#### Scenario: Two answers at once
- **WHEN** two answers to one asking arrive
- **THEN** one is stored, and the other gets a 409 with `AGL-COA-0208`

#### Scenario: Not due
- **WHEN** an answer names the next asking before the question is due
- **THEN** the reply is a 409 with `AGL-COA-0209`, and no model is called

#### Scenario: Forgotten question
- **WHEN** an answer makes no key point after several good reviews
- **THEN** the question comes back sooner than after the last good review
