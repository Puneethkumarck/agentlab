## MODIFIED Requirements

### Requirement: A question about code or docs gets an answer with sources
A mention with a question SHALL get one reply that holds a part in plain words, then the details, then a link to each source. The prompt SHALL ask for about 120 words, and an answer over 180 words SHALL be invalid. A mention without a question SHALL get a fixed reply that asks for one, with no model call. Once the daily cap is reached, `repodesk-daily-cap` says what a mention gets instead.

#### Scenario: Question about the code
- **WHEN** a person asks where a value is set and the model searches, reads the file and answers
- **THEN** the reply holds the plain part, the details and a link to that file at the commit that was read

#### Scenario: Mention without a question
- **WHEN** a message holds only the mention
- **THEN** the reply asks for a question and no model is called
