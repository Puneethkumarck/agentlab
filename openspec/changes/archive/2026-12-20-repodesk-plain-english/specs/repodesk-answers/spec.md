## ADDED Requirements

### Requirement: An answer is written in simple sentences
The prompt SHALL ask for the writing rules of ASD-STE100 Simplified Technical English in the plain part, the details and the missing part of a not-found answer: one idea in each sentence, at most 20 words in an instruction and 25 in another sentence, the active voice, common words, one word for one meaning, lists for three or more items, and names from the code and the project as they are. An answer with a sentence of more than 25 words in its plain part or its details SHALL be invalid, and the model SHALL be told which sentences are too long. Text in backticks SHALL count as one word and SHALL NOT end a sentence, nor SHALL a dot inside a number, a version or a file name. Each list item SHALL count as a sentence of its own.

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

## MODIFIED Requirements

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, nothing in it notifies a channel, a group or a person, and its sentences keep to the limit of words. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words
