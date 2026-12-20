## ADDED Requirements

### Requirement: A rate limit sends the model elsewhere
When GitHub limits the rate of calls, the model SHALL get `AGL-RPD-0110` with GitHub's reason, which names the time to wait when GitHub gives one. The error SHALL tell it not to call that tool again before then, a minute when no time is named, and to read files it knows or list folders instead. A wrong query and a refused access SHALL keep `AGL-RPD-0104`.

#### Scenario: Searches refused
- **WHEN** GitHub refuses a search with "rate limit exceeded. Retry after 35s"
- **THEN** the model reads the 35 seconds and that it should use another tool

#### Scenario: Wrong query
- **WHEN** GitHub cannot read a query
- **THEN** the model is told to change the arguments

## MODIFIED Requirements

### Requirement: A question about code or docs gets an answer with sources
A mention with a question SHALL get one reply that holds a part in plain words, then the details, then a link to each source. The prompt SHALL ask for about 120 words, and an answer over 216 words, a fifth more than the 180 the model is told, SHALL be invalid. A mention without a question SHALL get a fixed reply that asks for one, with no model call. Once the daily cap is reached, `repodesk-daily-cap` says what a mention gets instead.

#### Scenario: Question about the code
- **WHEN** a person asks where a value is set and the model searches, reads the file and answers
- **THEN** the reply holds the plain part, the details and a link to that file at the commit that was read

#### Scenario: Mention without a question
- **WHEN** a message holds only the mention
- **THEN** the reply asks for a question and no model is called

#### Scenario: Slightly too long
- **WHEN** an answer has 200 words
- **THEN** it is posted without a repair

### Requirement: An answer the sources do not hold is not found
When the sources do not hold the answer, the reply SHALL say so and name what is missing. The missing part SHALL be at most 240 characters, a fifth more than the 200 the model is told. The prompt SHALL ask for no counts or other facts in it, since it names no source. A run that ends without a valid answer SHALL get one fixed reply for its cause, which says what to do next, and the ⏳ SHALL go away.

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

#### Scenario: No count without a source
- **WHEN** a question is too broad for one run
- **THEN** the reply names what to ask instead, and gives no number of files or other things

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, it has one of the four kinds, nothing in it notifies a channel, a group or a person, and its text and its sentences are not more than a fifth over their limits of words. The checks of web addresses and of what notifies people SHALL hold for the cells of a table too. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, except in the cells of Slack's table, which show plain text as it is, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link, has no known kind or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words

#### Scenario: Foreign link in a cell
- **WHEN** a cell of a table holds a link to something that was not read, or calls the whole channel
- **THEN** the model is told once, as for the text

### Requirement: Each run is bounded and traced
A run SHALL use `claude-opus-5-5` with at most 16 steps, 120 seconds and 800,000 tokens, each a setting and checked between model calls. It SHALL be one trace that holds its cost, steps, outcome, the paths of its sources and, for an answer, its kind, and no text of the question or the answer.

#### Scenario: Trace of an answer
- **WHEN** a question is answered
- **THEN** one trace holds the run with its cost, steps, sources and the kind of the answer, and the model and tool calls below it

#### Scenario: Trace without an answer
- **WHEN** a run ends without an answer
- **THEN** its trace holds no kind

### Requirement: A GitHub failure is not told as "not found"
When GitHub could not be read during a run, because it was away, gave an unusable answer, rejected the token or limited the rate, and the run ends without an answer, the reply SHALL say that GitHub could not be read and what to do next, and SHALL name the missing part when the model gave one, and the log SHALL hold `AGL-RPD-0203`. A refusal and a guard come before it. So do, when the run read at least one source, a limit of steps or tokens and a "not found" given after the model was told to finish. It comes before the replies for time and for a run that repeats itself, since a failing GitHub causes both. A valid answer SHALL still be posted.

#### Scenario: GitHub away
- **WHEN** GitHub does not answer and the model gives up
- **THEN** the reply says that GitHub could not be read, and not that nothing was found

#### Scenario: Answer in spite of a failure
- **WHEN** one call fails and the model answers from another source it read
- **THEN** the answer is posted

#### Scenario: Limit after a failure
- **WHEN** one call fails and the run then uses up its steps or tokens
- **THEN** the reply is the one for a limit, which asks for a smaller question

#### Scenario: Told to finish after a failure
- **WHEN** a search is refused, the model is told to finish and names the missing part
- **THEN** the reply is the "not found" with that part

#### Scenario: Nothing could be read
- **WHEN** every call is refused until the steps are used up
- **THEN** the reply says that GitHub could not be read

### Requirement: An answer is written in simple sentences
The prompt SHALL ask for the writing rules of ASD-STE100 Simplified Technical English in the plain part, the details and the missing part of a not-found answer: one idea in each sentence, at most 20 words in an instruction and 25 in another sentence, the active voice, common words, one word for one meaning, lists for three or more items that no table holds, and names from the code and the project as they are. An answer with a sentence of more than 30 words, a fifth over the 25, in its plain part or its details SHALL be invalid, and the model SHALL be told which sentences are too long. Text in backticks SHALL count as one word and SHALL NOT end a sentence, nor SHALL a dot inside a number, a version or a file name. Each list item SHALL count as a sentence of its own.

#### Scenario: Long sentence repaired
- **WHEN** the details of the first answer hold a sentence of 31 words
- **THEN** the model is told that sentence's first words and its length, and the repaired answer is posted

#### Scenario: List
- **WHEN** the details name ten items, one on each line
- **THEN** each line is checked on its own

#### Scenario: Names with dots
- **WHEN** a sentence names `results.md` and version 2.4.1
- **THEN** it is one sentence

#### Scenario: Not found
- **WHEN** the missing part of a not-found answer is one sentence of 30 words within its limit of characters
- **THEN** it is posted without a repair

#### Scenario: Slightly long sentence
- **WHEN** the details hold a sentence of 26 words
- **THEN** the answer is posted without a repair
