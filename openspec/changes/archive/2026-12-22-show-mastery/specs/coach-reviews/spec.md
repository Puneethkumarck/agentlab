## MODIFIED Requirements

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
