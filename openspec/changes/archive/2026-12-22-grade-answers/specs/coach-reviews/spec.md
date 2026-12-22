## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: Deleting a learner deletes their reviews
Deleting everything about a learner SHALL delete their reviews and askings.

#### Scenario: Deleted learner
- **WHEN** everything about a learner is deleted
- **THEN** the first question of the course is new to them again

#### Scenario: Answer beside the deletion
- **WHEN** everything about a learner is deleted while an answer is being marked, also when the same question is asked for again before the marks arrive
- **THEN** no review is stored, and the answer gets a 409 with `AGL-COA-0209`

## REMOVED Requirements

### Requirement: An asking is answered once
**Reason**: Learners no longer rate themselves.
**Migration**: "An asking takes one answer" replaces it, with an answer in words.
