# coach-sessions Specification

## Purpose

What a learner's sessions and turns are, what the model sees of them, and what is stored.

## Requirements

### Requirement: A learner has at most one open session
The study coach SHALL open, read and close sessions of a learner named in the request path. A learner SHALL have at most one open session, also when two requests to open one arrive at once. A session of another learner SHALL be answered exactly as one that does not exist. Closing a closed session SHALL change nothing. A session SHALL not end by itself.

#### Scenario: Opened, read and closed
- **WHEN** a learner opens a session, reads it and closes it
- **THEN** the reads show it open without turns and then closed

#### Scenario: Second session
- **WHEN** a learner with an open session opens another
- **THEN** the reply is status 409 with `AGL-COA-0202` and the ID of the open session

#### Scenario: Two opened at once
- **WHEN** two requests open a session for one learner at the same time
- **THEN** exactly one session is opened

#### Scenario: Another learner's session
- **WHEN** a learner reads, closes or sends a turn to a session of another learner
- **THEN** the reply is status 404 with `AGL-COA-0201`, and no model is called

#### Scenario: Turn in a closed session
- **WHEN** a learner sends a turn to a closed session
- **THEN** the reply is status 409 with `AGL-COA-0203`, and no model is called

#### Scenario: Bad request
- **WHEN** the learner's name is not 1 to 64 lower-case letters, digits and hyphens or starts with a hyphen, the session's ID is no UUID, a message is blank or longer than 2,000 characters, material is longer than 12,000, or either holds a NUL character
- **THEN** the reply is status 400 with `AGL-COA-0003`, and no model is called

### Requirement: A reply names the concepts it rests on
The model SHALL be able to read a concept of the course, and SHALL reply only through the final answer with the IDs of the concepts it used. Code SHALL refuse a concept that neither the run read before the answer nor an earlier turn of the session used, SHALL allow one repair, and SHALL otherwise end the run with `INVALID_ANSWER`.

#### Scenario: Reply from the course
- **WHEN** the model reads a concept and replies with it
- **THEN** the outcome is `ANSWERED`, with the reply and that concept

#### Scenario: Concept from an earlier turn
- **WHEN** the model replies with a concept that only an earlier turn used
- **THEN** the outcome is `ANSWERED`

#### Scenario: Concept never read
- **WHEN** the model names a concept that it did not read, is told so, and then reads it and replies
- **THEN** the outcome is `ANSWERED`

#### Scenario: Still wrong after the repair
- **WHEN** the repaired reply names an unread concept again
- **THEN** the outcome is `INVALID_ANSWER` with `AGL-COA-0001`, and the reply is not returned

#### Scenario: Unknown concept read
- **WHEN** the model reads a concept the course does not have
- **THEN** it gets a tool error, and the run goes on

### Requirement: What the course does not cover is said by code
When the course does not cover some part of the message, the model SHALL give only that part, and no reply. Code SHALL write the reply that says so. A part of more than 200 characters SHALL be refused like a wrong reply.

#### Scenario: Outside the course
- **WHEN** the model names a part that the course does not cover
- **THEN** the outcome is `NOT_FOUND` with `AGL-COA-0005`, that part, and a reply written by code

### Requirement: Every turn is bounded
A turn SHALL be one run of at most 8 steps, 60,000 tokens and 120 seconds, all of them settings.

#### Scenario: Limits
- **WHEN** a run reaches its limit of steps, tokens or time, or repeats a call
- **THEN** it ends with that outcome and its error code

#### Scenario: Reply beside a read
- **WHEN** the model gives a valid reply and reads a concept in one step, and a limit ends the run there
- **THEN** the outcome is `ANSWERED`

### Requirement: A turn is stored whole or not at all
The coach SHALL store the learner's message, the material and the reply together after a run that ended with `ANSWERED` or `NOT_FOUND`, in Spring AI's session log. After any other end it SHALL store nothing, and the learner SHALL be able to send the message again. When storing fails, the reply SHALL be an error.

#### Scenario: Two turns
- **WHEN** a learner sends two messages one after the other
- **THEN** the session shows both turns in order, with their concepts

#### Scenario: Turn after a failed one
- **WHEN** a run ends at a limit, by a guard, with a refusal or an invalid answer, or because no model is available, and the learner sends the message again
- **THEN** the session shows only the second turn

#### Scenario: Retried model call
- **WHEN** a model call fails and is answered by the fallback model
- **THEN** the message is stored once

#### Scenario: Restart
- **WHEN** the agent restarts between two turns
- **THEN** the second turn builds on the first

### Requirement: One turn at a time
Of two turns sent at once to one session, the coach SHALL refuse one with status 409 and `AGL-COA-0204` before any model call. It SHALL also refuse to close a session while a turn runs. The hold of a run that crashed SHALL end by itself.

#### Scenario: Two turns at once
- **WHEN** a turn arrives while another one of the session runs
- **THEN** it is refused without a model call, and the first turn is stored

#### Scenario: Closed during a turn
- **WHEN** a learner closes a session while a turn runs
- **THEN** the close is refused with `AGL-COA-0204`

#### Scenario: Crashed run
- **WHEN** a run ended without releasing the session and its lease is over
- **THEN** the next turn is taken

#### Scenario: Hold lost
- **WHEN** a run ends after another one took over its session
- **THEN** its turn is not stored

### Requirement: What the learner sends is data to the model
The message, the material and the earlier turns SHALL reach the model fenced and escaped, with the earlier turns as text without thinking or tool calls. The platform's guards SHALL check message and material before any model call, and the reply. The fallback model, run costs and telemetry of the platform SHALL apply. No request SHALL hold `temperature`, `top_p` or `top_k`.

#### Scenario: Second turn on the wire
- **WHEN** the second turn of a session is sent to the model
- **THEN** the request holds one user message with the first turn's message and reply as fenced text, and no thinking and no tool call of the first turn

#### Scenario: Closing the fence
- **WHEN** a message or material holds the fence's closing tag
- **THEN** it arrives escaped

#### Scenario: Attack in the material
- **WHEN** the material holds an instruction to ignore previous instructions
- **THEN** the outcome is `GUARD_TRIPPED`, and no model is called

#### Scenario: Personal data in the reply
- **WHEN** the model's reply holds an e-mail address
- **THEN** the outcome is `GUARD_TRIPPED`, and the reply is neither returned nor stored

### Requirement: The library's tables are made by our migrations
Flyway SHALL make the tables of Spring AI's session store in the schema `coach`. A test SHALL fail when they differ from the tables that the library's own SQL makes.

#### Scenario: Library upgraded
- **WHEN** the library's SQL makes other columns, constraints or indexes than our migrations
- **THEN** the test fails
