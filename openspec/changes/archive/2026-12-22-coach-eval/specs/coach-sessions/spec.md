## MODIFIED Requirements

### Requirement: The older turns of a long session are summarised for the model
Before a turn, when the earlier turns that the model would see come to more than 6,000 tokens, the coach SHALL show the model a summary of the older turns and the last four turns word for word. Both numbers SHALL be settings.

#### Scenario: Below the limit
- **WHEN** the earlier turns are not above the limit
- **THEN** the model sees all of them, and no summary is asked for

#### Scenario: Above the limit
- **WHEN** the earlier turns are above the limit and there are more than four
- **THEN** the turn's request holds a summary of the older ones and the last four word for word

### Requirement: What the course does not cover is said by code
When the course covers nothing of what the learner asks, the model SHALL give only what is missing, and no reply. Code SHALL write the reply that says so. When the course covers a part of it, the model SHALL be told to explain that part and to say what it cannot tell. A missing part of more than 200 characters SHALL be refused like a wrong reply.

#### Scenario: Outside the course
- **WHEN** the model names a part that the course does not cover
- **THEN** the outcome is `NOT_FOUND` with `AGL-COA-0005`, that part, and a reply written by code

#### Scenario: Two questions, one covered
- **WHEN** a learner asks about a concept of the course and about something it does not cover
- **THEN** the instructions to the model ask for a reply about the concept
