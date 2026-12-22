# coach-sessions Specification

## Purpose

What a learner's sessions and turns are, what the model sees of them, and what is stored.

## Requirements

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
When the course covers nothing of what the learner asks, the model SHALL give only what is missing, and no reply. Code SHALL write the reply that says so. When the course covers a part of it, the model SHALL be told to explain that part and to say what it cannot tell. A missing part of more than 200 characters SHALL be refused like a wrong reply.

#### Scenario: Outside the course
- **WHEN** the model names a part that the course does not cover
- **THEN** the outcome is `NOT_FOUND` with `AGL-COA-0005`, that part, and a reply written by code

#### Scenario: Two questions, one covered
- **WHEN** a learner asks about a concept of the course and about something it does not cover
- **THEN** the instructions to the model ask for a reply about the concept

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

### Requirement: The older turns of a long session are summarised for the model
Before a turn, when the earlier turns that the model would see come to more than 6,000 tokens, the coach SHALL show the model a summary of the older turns and the last four turns word for word. Both numbers SHALL be settings.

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
- **THEN** the new session holds every turn up to there word for word, and the model sees no summary that covers a later turn

#### Scenario: Turn after a summary
- **WHEN** a learner forks a session after a turn that comes later than its newest summary
- **THEN** the model sees that summary and the turns after it in the new session

#### Scenario: Older summary
- **WHEN** a session has several summaries and is forked after a turn that the newest one covers
- **THEN** the fork starts with the newest summary that covers only copied turns

#### Scenario: Turn number below 1
- **WHEN** a learner forks a session after turn 0
- **THEN** the reply is a 400 with `AGL-COA-0003`

#### Scenario: Closed session
- **WHEN** a learner without an open session forks a closed one after its last turn
- **THEN** the new session goes on from there

#### Scenario: Unknown turn
- **WHEN** a learner forks a session after a turn it does not have
- **THEN** the reply is a 404 with `AGL-COA-0205`, and no session is opened or closed

#### Scenario: Fork while a turn runs
- **WHEN** a learner forks a session while a run holds their open session, be it this one or another
- **THEN** the reply is a 409 with `AGL-COA-0204`

#### Scenario: Session of another learner
- **WHEN** a learner forks a session that is not theirs
- **THEN** the reply is a 404 with `AGL-COA-0201`

### Requirement: The course decides where material disagrees with it
The coach SHALL be instructed to treat material as a text that can be wrong. Where it contradicts a note, or leaves out a part so that its claim is no longer right, the reply SHALL NOT repeat the claim as true and SHALL say what the course says instead. What a reply adds from the course to the content of a material SHALL be named as the course's.

#### Scenario: Claim that falls short of the note
- **WHEN** the learner asks for a summary of an article that names two of three things which a note names
- **THEN** the reply says that the course names the third as well

#### Scenario: Claim against the note
- **WHEN** an article says the opposite of a note
- **THEN** the reply says what the article says and that the course says otherwise

#### Scenario: Article that is right
- **WHEN** a summary adds a point of the course that the article does not have
- **THEN** the reply says that the point is the course's

### Requirement: A reply keeps to what was asked
The coach SHALL be instructed to reply to what the learner's message asks and to leave out what else a note holds, to keep the strength of what a note says, and to use only examples that fit the note.

#### Scenario: Narrow message
- **WHEN** the learner asks for one thing out of a note that holds several
- **THEN** the reply explains that thing and not the others

#### Scenario: Rule of a note
- **WHEN** a note says that something is needed
- **THEN** the reply does not turn it into something that may be needed, nor the note's example into a rule
