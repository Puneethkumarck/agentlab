## MODIFIED Requirements

### Requirement: A learner has at most one open session
The study coach SHALL open, read and close sessions of a learner named in the request path. A learner SHALL have at most one open session, also when two requests to open one arrive at once. Opening a session SHALL close the one that is open, and SHALL be refused while a turn runs in it. A session of another learner SHALL be answered exactly as one that does not exist. Closing a closed session SHALL change nothing. A session SHALL not end by itself.

#### Scenario: Opened, read and closed
- **WHEN** a learner opens a session, reads it and closes it
- **THEN** the reads show it open without turns and then closed

#### Scenario: Second session
- **WHEN** a learner with an open session opens another
- **THEN** the first one is closed, and the new one is open

#### Scenario: Two opened at once
- **WHEN** two requests open a session for one learner at the same time
- **THEN** exactly one of the learner's sessions is open afterwards

#### Scenario: Another learner's session
- **WHEN** a learner reads, closes or sends a turn to a session of another learner
- **THEN** the reply is status 404 with `AGL-COA-0201`, and no model is called

#### Scenario: Turn in a closed session
- **WHEN** a learner sends a turn to a closed session
- **THEN** the reply is status 409 with `AGL-COA-0203`, and no model is called

#### Scenario: Bad request
- **WHEN** the learner's name is not 1 to 64 lower-case letters, digits and hyphens or starts with a hyphen, the session's ID is no UUID, a message is blank or longer than 2,000 characters, material is longer than 12,000, or either holds a NUL character
- **THEN** the reply is status 400 with `AGL-COA-0003`, and no model is called

#### Scenario: Opened during a turn
- **WHEN** a learner opens a session while a turn runs in the open one
- **THEN** the reply is status 409 with `AGL-COA-0204`, and the open one stays open
