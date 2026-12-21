## ADDED Requirements

### Requirement: A "why" question gets the recorded reason
The prompt SHALL say that a "why" question asks for the problem or the decision that led to a thing, and where to look for it: the README and the decision records of that part, then issues and pull requests. When no reason is recorded, the answer SHALL say so beside the facts it did find, and SHALL NOT give a description of the thing as its reason.

#### Scenario: Reason away from the setting
- **WHEN** a person asks why a limit has its value, and an issue or a README names the reason
- **THEN** the answer gives that reason and cites where it was read

#### Scenario: No reason recorded
- **WHEN** nothing the agent reads says why a value was chosen
- **THEN** the answer gives the value and says that no reason is recorded

### Requirement: An answer is in the language of its question
The prompt SHALL ask for the answer, a not-found answer included, in the language of the question, with names from the code unchanged. The limits on sentences and words SHALL hold for scripts with other marks at the end of a sentence and for scripts without spaces. A not-found reply SHALL open with an English sentence unless the model wrote the opening in the language of the question. Replies that code writes without the model SHALL stay in English. A diagram with a letter the font lacks SHALL NOT be posted.

#### Scenario: Question in Japanese
- **WHEN** a person asks in Japanese where a limit is set
- **THEN** the answer is in Japanese and names the setting as the code does

#### Scenario: Nothing found in German
- **WHEN** the model opens its not-found answer with a German sentence that names the repository, and a colon
- **THEN** the reply is that text, without an English sentence before it

#### Scenario: Four Japanese sentences
- **WHEN** the plain part has four sentences that end with "。" and have no spaces between them
- **THEN** three stay there and the fourth starts the details

#### Scenario: Letters the font lacks
- **WHEN** a diagram has a box with such a letter
- **THEN** the answer is posted without a picture, and the log has a warning

## MODIFIED Requirements

### Requirement: A question about code or docs gets an answer with sources
A mention with a question SHALL get one reply that holds a part in plain words, then the details, then a link to each source. The plain part SHALL have at most three sentences: code SHALL move what comes after the third to the start of the details, without a call of the model. The prompt SHALL ask for about 120 words, and an answer over 300 words SHALL be invalid. A mention without a question SHALL get a fixed reply that asks for one, with no model call. Once the daily cap is reached, `repodesk-daily-cap` says what a mention gets instead.

#### Scenario: Question about the code
- **WHEN** a person asks where a value is set and the model searches, reads the file and answers
- **THEN** the reply holds the plain part, the details and a link to that file at the commit that was read

#### Scenario: Mention without a question
- **WHEN** a message holds only the mention
- **THEN** the reply asks for a question and no model is called

#### Scenario: Longer than asked
- **WHEN** an answer has 200 words
- **THEN** it is posted without a repair

#### Scenario: Four sentences
- **WHEN** the model gives four sentences in the plain part
- **THEN** the reply has three there, the fourth starts the details, and the model is not called again
