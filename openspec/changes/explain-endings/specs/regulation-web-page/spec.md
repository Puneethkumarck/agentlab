## ADDED Requirements

### Requirement: Every ending without an answer is explained
The page SHALL say in a sentence of its own for every code in the assistant's list of error codes why there is no answer and what to do. It SHALL show the code as a link to its explanation. A sentence SHALL be announced.

#### Scenario: Code without a sentence
- **WHEN** the list of error codes holds a code that the page has no sentence for
- **THEN** a unit test fails, also when nothing else has changed

#### Scenario: Unknown code
- **WHEN** a run ends, or a call fails, with a code the page does not know
- **THEN** the page shows the general sentence and the code

#### Scenario: Not found
- **WHEN** the laws held do not answer a part of the question
- **THEN** the page names that part, and the outside act when there is one

#### Scenario: Both models fail
- **WHEN** neither model answers
- **THEN** the page says so and shows the run's ID, and sends the question again only on a click
