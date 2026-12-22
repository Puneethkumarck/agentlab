## ADDED Requirements

### Requirement: A second check confirms each memory
When code accepts proposals, one more model call SHALL decide for each whether the quote supports the statement. The call SHALL see only the quotes and the statements. It SHALL be a stage of the run with low effort. Only a proposal with the verdict that its quote supports it SHALL be stored.

#### Scenario: Request of the check
- **WHEN** a turn with material has an accepted proposal
- **THEN** the check's request holds the quote and the statement, and nothing of the material, the reply, the earlier turns or the rest of the message

#### Scenario: True quote, false statement
- **WHEN** the check says that the quote does not support the statement
- **THEN** the proposal is refused with `NOT_SUPPORTED`

#### Scenario: Statement about knowledge
- **WHEN** the check says that the statement is about how well the learner knows something
- **THEN** the proposal is refused with `KNOWN_FROM_REVIEWS`

#### Scenario: Statement about the subject
- **WHEN** the check says that the statement is about the subject and not about the learner
- **THEN** the proposal is refused with `ABOUT_THE_SUBJECT`

#### Scenario: Nothing to check
- **WHEN** code refuses every proposal, or there is none
- **THEN** no check is called

### Requirement: The second check fails closed
When the check fails, gives no valid verdicts or the run's budget is used up, every proposal SHALL be refused with `NOT_CHECKED`, and the turn SHALL still end with its reply.

#### Scenario: Failed check
- **WHEN** both models fail, refuse or give verdicts that do not match the proposals
- **THEN** the turn is answered and stored, and no memory is stored

#### Scenario: Used-up budget
- **WHEN** the reply used the run's last model call
- **THEN** the turn is answered and stored, and no memory is stored
