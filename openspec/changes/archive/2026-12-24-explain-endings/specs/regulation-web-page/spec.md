## ADDED Requirements

### Requirement: Every ending without an answer is explained
The page SHALL say in a sentence of its own for every code in the assistant's list of error codes why there is no answer and what to do. It SHALL show the code, linked to the list of error codes, in every message about a failure or an ending. `AGL-REG-0203` is no failure while the page waits. A sentence SHALL be announced.

#### Scenario: Code without a sentence
- **WHEN** the list of error codes holds a code that the page has no sentence for
- **THEN** a unit test fails, also when nothing else has changed

#### Scenario: Unknown code
- **WHEN** a run ends, or a call fails, with a code the page does not know
- **THEN** the page shows the general sentence and the code

#### Scenario: Not found
- **WHEN** the laws held do not answer a part of the question
- **THEN** the page names that part, and the outside act when there is one, and no code in these words becomes a link

#### Scenario: Both models fail
- **WHEN** neither model answers
- **THEN** the page says so and shows the run's ID, and sends the question again only on a click

## MODIFIED Requirements

### Requirement: The answer stands beside the law
The page SHALL show each claim with all its citations, each with pinpoint and words; the acts cited with version date and origin; the agent's notice; and the run's ID. Text SHALL be shown as text, and an origin as a link only when it is a web address.

#### Scenario: Answer
- **WHEN** the agent answers
- **THEN** the page shows the question asked, each claim beside the words of every provision it cites, the acts, the notice and the run's ID

#### Scenario: Marks in an answer
- **WHEN** a claim or a provision holds marks such as `<b>`, or an act's origin is no web address
- **THEN** the page shows them as they are, without a link

#### Scenario: No answer
- **WHEN** a run ends without an answer, or a question fails
- **THEN** the page says so in a sentence with the code

#### Scenario: Failure that may have cost money
- **WHEN** the connection is lost, the agent reports a failure after a model may have been asked, or the page cannot read the reply
- **THEN** the page says so, and that the question may still have cost money
