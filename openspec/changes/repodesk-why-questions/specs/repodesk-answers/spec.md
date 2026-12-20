## ADDED Requirements

### Requirement: A "why" question gets the recorded reason
The prompt SHALL say that a "why" question asks for the problem or the decision that led to a thing, and where to look for it: the README and the decision records of that part, then issues and pull requests. When no reason is recorded, the answer SHALL say so beside the facts it did find, and SHALL NOT give a description of the thing as its reason.

#### Scenario: Reason away from the setting
- **WHEN** a person asks why a limit has its value, and an issue or a README names the reason
- **THEN** the answer gives that reason and cites where it was read

#### Scenario: No reason recorded
- **WHEN** nothing the agent reads says why a value was chosen
- **THEN** the answer gives the value and says that no reason is recorded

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
