## ADDED Requirements

### Requirement: A learner can fork a session after a turn
The coach SHALL make a new session with copies of the turns up to a named one, each with its number, run, time, message, material and reply. The new session SHALL name the session and the turn it came from. It SHALL become the learner's open session, and the one open until then SHALL be closed. The forked session SHALL keep all its turns.

#### Scenario: Fork after an earlier turn
- **WHEN** a learner forks a session of three turns after its first
- **THEN** the new session holds that turn as it was, names its origin and is open, and the first session is closed with its three turns

#### Scenario: Two continuations
- **WHEN** a learner forks a session twice after the same turn and goes on differently in each
- **THEN** each fork holds the common turns and its own

#### Scenario: Fork of a fork
- **WHEN** a learner forks a session that is itself a fork
- **THEN** the new session names the fork it came from

#### Scenario: Turn that a summary covers
- **WHEN** a learner forks a session after a turn that a summary covers
- **THEN** the new session holds every turn up to there word for word, and the model sees them without that summary

#### Scenario: Turn after a summary
- **WHEN** a learner forks a session after a turn that comes later than its newest summary
- **THEN** the model sees that summary and the turns after it in the new session

#### Scenario: Unknown turn
- **WHEN** a learner forks a session after a turn it does not have
- **THEN** the reply is a 404 with `AGL-COA-0205`, and no session is opened or closed

#### Scenario: Fork while a turn runs
- **WHEN** a learner forks a session while a run holds their open session
- **THEN** the reply is a 409 with `AGL-COA-0204`

#### Scenario: Session of another learner
- **WHEN** a learner forks a session that is not theirs
- **THEN** the reply is a 404 with `AGL-COA-0201`
