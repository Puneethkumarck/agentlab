## ADDED Requirements

### Requirement: Several things with the same fields are shown in a table
An answer MAY hold one table, which the model gives as column names and rows of plain text, and code SHALL build Slack's table from it. A table SHALL have 2 to 4 columns, 3 to 10 rows with a cell for each column, a name of its own for each column, and at most 80 words and 1,000 characters, which do not count toward the words of the text. The prompt SHALL ask for a table only when the answer lists the status of three or more things, or compares them, by the same fields.

#### Scenario: Status of several issues
- **WHEN** an answer holds a table of three issues with their state
- **THEN** the reply shows it as a Slack table between the details and the sources

#### Scenario: Table too large
- **WHEN** a table has more than 10 rows, 4 columns or 80 words
- **THEN** the model is told once, and the repaired answer is posted

#### Scenario: Two things
- **WHEN** a table has fewer than three rows
- **THEN** the model is told once to put it into the text

### Requirement: The text of a message holds the whole answer
A message with a table SHALL also have a text version with everything the answer says, the table as one line per row that names each column. When Slack refuses the message with the table, the text version SHALL be posted in its place, once.

#### Scenario: Notification or screen reader
- **WHEN** an answer with a table is posted
- **THEN** the text of the message holds the plain part, the details, each row and the sources

#### Scenario: Slack refuses the table
- **WHEN** Slack answers the message with the table with an error such as `invalid_blocks`
- **THEN** the thread gets the answer as text

## MODIFIED Requirements

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, it has one of the four kinds, nothing in it notifies a channel, a group or a person, and its sentences keep to the limit of words. The checks of web addresses and of what notifies people SHALL hold for the cells of a table too. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, except in the cells of Slack's table, which show plain text as it is, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link, has no known kind or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words

#### Scenario: Foreign link in a cell
- **WHEN** a cell of a table holds a link to something that was not read, or calls the whole channel
- **THEN** the model is told once, as for the text

### Requirement: An answer is written in simple sentences
The prompt SHALL ask for the writing rules of ASD-STE100 Simplified Technical English in the plain part, the details and the missing part of a not-found answer: one idea in each sentence, at most 20 words in an instruction and 25 in another sentence, the active voice, common words, one word for one meaning, lists for three or more items that no table holds, and names from the code and the project as they are. An answer with a sentence of more than 25 words in its plain part or its details SHALL be invalid, and the model SHALL be told which sentences are too long. Text in backticks SHALL count as one word and SHALL NOT end a sentence, nor SHALL a dot inside a number, a version or a file name. Each list item SHALL count as a sentence of its own.

#### Scenario: Long sentence repaired
- **WHEN** the details of the first answer hold a sentence of 26 words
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
