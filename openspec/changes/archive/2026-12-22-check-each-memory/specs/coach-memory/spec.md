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

## MODIFIED Requirements

### Requirement: The model proposes and code decides
The model SHALL be able to propose memories with its reply, each with a kind (fact or preference), a statement, a quote and the memory it replaces, if there is one. Code SHALL store a proposal only when every rule below holds and the second check supports it. A refused proposal SHALL NOT change the turn's outcome.

#### Scenario: Fact in the learner's words
- **WHEN** a proposal quotes the learner's message, and the second check supports it
- **THEN** it is stored, and the reply lists it as remembered with its ID

#### Scenario: Refused proposal
- **WHEN** a proposal breaks a rule
- **THEN** the turn is answered and stored, and the reply lists the proposal as refused with the reason

#### Scenario: Turn that is not stored
- **WHEN** a run ends without a reply, or its turn cannot be stored
- **THEN** no memory of it is stored

### Requirement: A newer memory can replace an older one
A proposal SHALL be able to name a memory that this run was shown. The older one SHALL then be superseded: it keeps its text and gets the time it ended, and the model no longer sees it.

#### Scenario: Fact that changed
- **WHEN** a learner says that their evenings are gone and they have the mornings
- **THEN** the new memory is current, and the old one has an end and names the new one

#### Scenario: Unknown memory
- **WHEN** a proposal names a memory that this run was not shown
- **THEN** it is refused with `UNKNOWN_MEMORY`

#### Scenario: Memory replaced twice
- **WHEN** a second proposal of a turn replaces the same memory as an earlier one that is stored
- **THEN** it is refused with `UNKNOWN_MEMORY`
