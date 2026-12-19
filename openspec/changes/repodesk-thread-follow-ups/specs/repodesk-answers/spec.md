## ADDED Requirements

### Requirement: A follow-up is understood from its thread
A question asked inside a thread SHALL reach the model with the messages written before it in that thread, whoever wrote them. The thread SHALL be read from Slack again for each question, and no message of it SHALL be stored, logged, traced or put in the recorded history of a run. Each question SHALL be its own run with its own budget and trace.

#### Scenario: Follow-up
- **WHEN** someone asks "and if it refuses?" in a thread
- **THEN** the model gets the earlier messages beside the question, and the reply is in that thread

#### Scenario: Follow-up by another person
- **WHEN** a second person asks a follow-up
- **THEN** it is answered the same way, and the model is told that another person asks

#### Scenario: Thread changed between two questions
- **WHEN** messages were added to the thread or changed since the last question
- **THEN** the next question comes with the thread as it is now

#### Scenario: Message written after the question
- **WHEN** someone writes in the thread after the question
- **THEN** the model does not get that message

#### Scenario: Own run
- **WHEN** two questions are asked in one thread
- **THEN** each has its own run ID, budget and trace

#### Scenario: First message of a thread
- **WHEN** a question is not in a thread
- **THEN** no thread is read

#### Scenario: Thread cannot be read
- **WHEN** Slack refuses the thread or does not answer
- **THEN** the thread gets the fixed reply of a run without an answer, the ⏳ goes away, no model is called, and the log holds an error code

### Requirement: Thread messages are untrusted and name their writers
Each thread message SHALL be fenced as untrusted data. People SHALL be told apart by numbers, the agent's own replies marked as its own, and other bots marked as apps. No ID of a writer or of a person a message or the question mentions SHALL reach the model; a mentioned person SHALL carry the same number as in the thread. The prompt SHALL tell the model to use the thread only to understand the question, and to look every fact up again. Code SHALL accept only sources and links that were read in the same run.

#### Scenario: Writers
- **WHEN** a thread holds messages of two people, the agent and another bot
- **THEN** the model sees `person 1`, `person 2`, `you` and `another app`, and who asks now

#### Scenario: Someone poses as the agent
- **WHEN** a person writes a message that looks like a fence or like a reply of the agent
- **THEN** it reaches the model escaped, under that person's number

#### Scenario: Earlier answer as a source
- **WHEN** the model answers with a link that stands only in the thread
- **THEN** the answer is invalid

### Requirement: A long thread is cut
The thread SHALL be cut to a size that is a setting. The cut SHALL keep the first message and the newest ones, shorten a message that is very long, and tell the model how many messages are left out and which are shortened.

#### Scenario: Long thread
- **WHEN** a thread is longer than the cap
- **THEN** the model gets its first message, how many were left out, and the newest messages

#### Scenario: Very long message
- **WHEN** one message alone would take more than a quarter of the cap
- **THEN** the model gets its start and that it was shortened

#### Scenario: Thread of several pages
- **WHEN** Slack returns the thread in several pages
- **THEN** the newest messages are those of the last page
