# coach-course Specification

## Purpose

What the study coach's course holds, when it is refused, and how a caller sees it.

## Requirements

### Requirement: The course is one file written for this repository
The study coach SHALL read its course from one YAML file, whose place is a setting (`coach.course.file`). The file SHALL hold the course's title and about 12 concepts on building AI agents, each with an ID, a title, a note of 100 to 300 words, the IDs of the concepts it needs first, and two or three questions. Each question SHALL have an ID, a text, its key points and a hint. The agent SHALL never write to the file.

#### Scenario: Default course
- **WHEN** the default file is read
- **THEN** it holds 12 concepts, every note has 100 to 300 words, and every concept has two or three questions with key points and a hint

#### Scenario: Another course
- **WHEN** the setting names another file
- **THEN** the agent teaches the concepts of that file

### Requirement: A course that contradicts itself stops the start
The start SHALL fail, with a message that names the concept or question, when two concepts or two questions have one ID, an ID is not lower-case letters and digits with single hyphens between them, a prerequisite is no concept of the course, concepts need each other in a circle, a concept has no questions, a question has no key points, or a text is blank. It SHALL also fail when the course has no title or no concept.

#### Scenario: Same ID twice
- **WHEN** two concepts, or two questions of different concepts, have one ID
- **THEN** the agent does not start, and the message names the ID

#### Scenario: Unknown prerequisite
- **WHEN** a concept needs an ID that no concept has
- **THEN** the agent does not start, and the message names both

#### Scenario: Circle
- **WHEN** concept a needs b, b needs c and c needs a
- **THEN** the agent does not start, and the message shows the circle

#### Scenario: Question without key points
- **WHEN** a question has no key points, or the field is left out
- **THEN** the agent does not start, and the message names the question

### Requirement: A course file that is not written as one stops the start
The start SHALL fail when the file cannot be read, or has a field the agent does not know, a field twice or an empty list item. The message SHALL name the file, and the line where there is one.

#### Scenario: Misspelt field
- **WHEN** the file has a field the agent does not know
- **THEN** the agent does not start, and the message names the file and the line

### Requirement: A caller sees the course without its answers
`GET /v1/concepts` SHALL give the course's title and its concepts in the file's order, each with its ID, title, prerequisites and number of questions. `GET /v1/concepts/{id}` SHALL give one concept's ID, title, prerequisites and note. Neither SHALL contain a question's text, a key point or a hint. A failure SHALL be an API error with an `AGL-COA` code.

#### Scenario: Concepts listed
- **WHEN** a caller asks for the concepts
- **THEN** the reply lists them in the file's order with title, prerequisites and number of questions, and holds no key point and no hint

#### Scenario: One concept
- **WHEN** a caller asks for one concept
- **THEN** the reply holds its note, and no key point and no hint

#### Scenario: Unknown concept
- **WHEN** a caller asks for a concept the course does not have
- **THEN** the reply is status 404 with `AGL-COA-0200`

### Requirement: The coach keeps a schema of its own
The study coach SHALL keep its tables in the schema `coach` of the shared Postgres, made at the start.

#### Scenario: First start
- **WHEN** the agent starts on an empty database
- **THEN** the schema `coach` exists, and nothing of the agent is outside it

### Requirement: The study coach runs in the local stack
The stack SHALL run the study coach on host port 8084, on loopback only, with a readiness health check, its images pinned by tag and digest, and only the Anthropic key, the host and password of Postgres and the OTLP settings in its environment. It SHALL start without a key, and show its course. It SHALL start once Grafana LGTM and Postgres report healthy. Its README SHALL say how to ask for the course.

#### Scenario: Started with the stack
- **WHEN** the stack is started
- **THEN** the study coach reports healthy and lists its concepts on port 8084

#### Scenario: No key
- **WHEN** the study coach is started without an Anthropic key
- **THEN** it starts and lists its concepts
