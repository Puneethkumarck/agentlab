## ADDED Requirements

### Requirement: The older turns of a long session are summarised for the model
Before a turn, when the earlier turns that the model would see come to more than 12,000 tokens, the coach SHALL show the model a summary of the older turns and the last four turns word for word. Both numbers SHALL be settings.

#### Scenario: Below the limit
- **WHEN** the earlier turns are not above the limit
- **THEN** the model sees all of them, and no summary is asked for

#### Scenario: Above the limit
- **WHEN** the earlier turns are above the limit and there are more than four
- **THEN** the turn's request holds a summary of the older ones and the last four word for word

### Requirement: What a summary is written from
The summary SHALL be written from the previous summary, if there is one, and the turns that are no longer shown, without their material. The concepts of the summarised turns SHALL stay visible to the model. A summary that is blank or longer than 4,000 characters SHALL be refused like a wrong reply.

#### Scenario: Second summary
- **WHEN** the summary and the turns after it are above the limit again
- **THEN** a new summary is written from the first one and the turns that are no longer shown

#### Scenario: Material
- **WHEN** a turn with material is summarised
- **THEN** the request for the summary does not hold the material

#### Scenario: Concept of a summarised turn
- **WHEN** a reply names a concept that only a summarised turn used
- **THEN** it is accepted

### Requirement: A summary changes nothing that is stored
Reading a session SHALL return all its turns, also those that were summarised. The summary SHALL be stored together with the turn it was written for, or not at all.

#### Scenario: Session read after a summary
- **WHEN** a learner reads a session with a summary
- **THEN** it shows every turn as it was

#### Scenario: Failed turn after a summary
- **WHEN** a summary was written and the turn then ends without an answer
- **THEN** no summary is stored, and the next turn asks for one again

#### Scenario: Turn sent while a summary is written
- **WHEN** a second turn arrives while the first one's summary is being written
- **THEN** it is refused with `AGL-COA-0204`, and the first turn is stored

### Requirement: A summary is part of the turn's run
The steps, tokens and cost of a summary SHALL count in the turn's run. The platform's guards, fallback model and trace SHALL apply to it. The message SHALL be checked by the input guard before a summary is asked for. When no valid summary comes back, the turn SHALL go on with all earlier turns as far as the run's budget allows, and the log SHALL say so.

#### Scenario: Failed summary
- **WHEN** the summary is invalid after its repair, is refused, or no model gives one
- **THEN** the turn's request holds every earlier turn, and the log names the run and the reason

#### Scenario: Attack in the message of a long session
- **WHEN** a message with an instruction to ignore previous instructions is sent to a session above the limit
- **THEN** the outcome is `GUARD_TRIPPED`, and no model is called
