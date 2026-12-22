# coach-memory Specification

## Purpose

TBD - created by archiving change remember-the-learner. Update Purpose after archive.

## Requirements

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

### Requirement: A memory needs the learner's own words
The quote SHALL stand word for word in this turn's message, outside quoted lines and code blocks. Differences in white space and typographic quote marks SHALL NOT matter. The coach SHALL store the whole sentences the quote stands in.

#### Scenario: Words from the material
- **WHEN** the quote stands only in the material
- **THEN** the proposal is refused with `FROM_MATERIAL`

#### Scenario: Words from quoted text
- **WHEN** the quote stands only in a line that starts with `>` or in a code block
- **THEN** the proposal is refused with `FROM_QUOTED_TEXT`

#### Scenario: Words nobody wrote
- **WHEN** the quote stands in none of them
- **THEN** the proposal is refused with `NOT_IN_MESSAGE`

#### Scenario: Words cut out of a sentence
- **WHEN** the model quotes "an expert" from "I am not an expert."
- **THEN** the stored quote is "I am not an expert."

#### Scenario: Abbreviation before the words
- **WHEN** the model quotes "an expert" from "I am not... an expert."
- **THEN** the stored quote is the whole message

### Requirement: A memory is short, safe and new
A statement SHALL have 1 to 200 characters. The platform's guards SHALL pass the statement and the quote. A statement that equals a current one, letter case aside, SHALL NOT be stored twice. At most five proposals of a turn SHALL be considered.

#### Scenario: Reasons
- **WHEN** a proposal has another kind, a blank or long statement, an instruction to a model or personal data, the text of a current memory, or is the sixth of its turn
- **THEN** it is refused with `UNKNOWN_KIND`, `NOT_SHORT`, `GUARD`, `ALREADY_REMEMBERED` or `TOO_MANY`

#### Scenario: Personal data
- **WHEN** a guard refuses a proposal
- **THEN** the reply names the reason without the statement, and the turn is answered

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

### Requirement: Memories reach the model as data
At most 30 current memories, the newest, SHALL go into each turn, fenced and escaped. They SHALL be those of the turn's learner only.

#### Scenario: Later session
- **WHEN** the learner opens another session after a restart
- **THEN** the turn's request holds what was remembered before

#### Scenario: Another learner
- **WHEN** another learner sends a turn
- **THEN** the request holds none of it

### Requirement: The learner sees and deletes memories
A learner SHALL be able to list their memories with quote, session and turn, and to delete one for good. They SHALL be able to delete everything the coach holds about them.

#### Scenario: Deleted memory
- **WHEN** a learner deletes a memory
- **THEN** it is neither listed nor shown to the model, and its text is not in the memory table

#### Scenario: Memory of another learner
- **WHEN** a learner deletes a memory that is not theirs
- **THEN** the reply is a 404 with `AGL-COA-0206`, and the memory stays

#### Scenario: Everything
- **WHEN** a learner is deleted
- **THEN** their sessions, with forks, and memories are gone, and those of others stay

#### Scenario: Everything during a turn
- **WHEN** a learner is deleted while one of their turns runs
- **THEN** the reply is a 409 with `AGL-COA-0204`, and nothing is deleted

### Requirement: Refused memories are audited without their text
Each refused proposal SHALL be in the audit log with its run, kind and reason, and without statement or quote. The guards' decisions on it SHALL be audited too.

#### Scenario: Audit entry
- **WHEN** a proposal is refused
- **THEN** the audit log holds a `memory_refused` event without the text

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
