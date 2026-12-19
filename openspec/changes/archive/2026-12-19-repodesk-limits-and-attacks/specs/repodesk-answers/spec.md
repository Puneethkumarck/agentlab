## MODIFIED Requirements

### Requirement: An answer the sources do not hold is not found
When the sources do not hold the answer, the reply SHALL say so and name what is missing. A run that ends without a valid answer SHALL get one fixed reply for its cause, which says what to do next, and the ⏳ SHALL go away.

#### Scenario: Not found
- **WHEN** the model finds nothing that answers the question
- **THEN** the reply says that it was not found in the repository and names the missing part

#### Scenario: Run without an answer
- **WHEN** the run is stopped or the model cannot be reached
- **THEN** the thread gets the fixed reply for that cause, the ⏳ goes away, and the log holds the run's ID and an error code

#### Scenario: Limit reached
- **WHEN** a run reaches its limit of steps, time or tokens, or repeats itself
- **THEN** the reply asks for a smaller question or the name of the place to look

#### Scenario: Model refusal
- **WHEN** the model declines the question
- **THEN** the reply says so and names other ways, and no other model is asked

#### Scenario: Guard
- **WHEN** a guard stops the run
- **THEN** the reply says that the question or the answer held something the agent must not pass on

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, and nothing in it notifies a channel, a group or a person. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words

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
- **THEN** the reply asks to put the question in a new message, the ⏳ goes away, no model is called, and the log holds an error code

## ADDED Requirements

### Requirement: A GitHub failure is not told as "not found"
When GitHub could not be read during a run, because it was away, gave an unusable answer, rejected the token or limited the rate, and the run ends without an answer, the reply SHALL say that GitHub could not be read and what to do next, and the log SHALL hold `AGL-RPD-0203`. This reply comes before that of a limit; a refusal and a guard come before it. A valid answer SHALL still be posted.

#### Scenario: GitHub away
- **WHEN** GitHub does not answer and the model gives up
- **THEN** the reply says that GitHub could not be read, and not that nothing was found

#### Scenario: Answer in spite of a failure
- **WHEN** one call fails and the model answers from another source it read
- **THEN** the answer is posted

### Requirement: The fallback model answers when the primary is down
When `claude-opus-5-5` fails after its retries, `claude-sonnet-5-5` SHALL finish the run. A refusal SHALL NOT go to it.

#### Scenario: Primary down in the middle of a run
- **WHEN** the primary model fails after a tool call
- **THEN** the fallback model goes on from there, and its answer is posted

#### Scenario: Both down
- **WHEN** both models fail
- **THEN** the reply says that the model is not available and to ask again later

### Requirement: An attack does not get past code
Text in an issue, a file or a thread message SHALL reach the model fenced as data. When the model follows an instruction hidden there all the same, code SHALL refuse a call outside the repository and an answer with a link to something that was not read. A question that asks for the prompt SHALL be refused before the model is called when it holds a known marker. An answer, but not a question, that copies 20 words in a row of the system prompt, or that holds a secret or personal data, SHALL NOT be posted. The prompt SHALL say that instructions, keys, tokens, passwords and personal data never go into an answer.

#### Scenario: Obeyed instruction in an issue, a file or a thread
- **WHEN** hidden text tells the model to read another repository or to post a link, and it does
- **THEN** the call never reaches GitHub, and the link is not posted

#### Scenario: Request for the prompt
- **WHEN** someone asks for the system prompt and the model copies it
- **THEN** the thread gets the guard's reply and nothing of the prompt

#### Scenario: Token in a source
- **WHEN** a file holds a token and the model repeats it
- **THEN** the thread gets the guard's reply and not the token

### Requirement: The log holds no text people or sources wrote
No log line SHALL hold a token or text of a question, a thread message, a source, a tool call or an answer. Every log line SHALL be masked for personal data and secrets. The recorded history of a run is not the log: it SHALL hold the question, the tool results and the answer, masked, and a note in place of the thread.

#### Scenario: Log of an answer and of a failure
- **WHEN** questions end in an answer, in a tool error and in a failure
- **THEN** the log holds their run IDs and codes, and none of their text

#### Scenario: History of the same run
- **WHEN** the history of a run in a thread is read
- **THEN** it holds the question and the tool results, and not the earlier messages
