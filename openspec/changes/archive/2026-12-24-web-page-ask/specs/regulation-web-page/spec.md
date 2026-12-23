## ADDED Requirements

### Requirement: A person can ask a question
The page SHALL let a person ask a question about all acts or the ones they choose, and SHALL say that each question costs money. It SHALL refuse a blank question and one longer than 2,000 characters without a request, and show how many characters are left when 200 or fewer are, or how many there are too many. The question SHALL stay in the box after an answer, an ending or a failure.

#### Scenario: Question with no act chosen
- **WHEN** a person asks and has chosen no act
- **THEN** the question goes to the agent for all acts

#### Scenario: Question about chosen acts
- **WHEN** a person asks with the keyboard alone and has chosen an act
- **THEN** the question goes to the agent for that act only

#### Scenario: Blank or too long question
- **WHEN** a person asks a blank question, or one that is too long
- **THEN** the page says what to change, moves to the question and sends nothing, and an earlier answer stays

### Requirement: One click sends one question
A question SHALL be sent once for each click. Only `AGL-REG-0203` SHALL be followed by another try without a click.

#### Scenario: Second click while a question runs
- **WHEN** a person clicks again before the question has ended
- **THEN** no second question is sent, and the scripted model is asked no more often than one question needs

#### Scenario: Nothing sends it again
- **WHEN** a question fails, the connection is lost, the person returns to the tab, or the page is loaded again
- **THEN** no question is sent

#### Scenario: Question before the laws are stored
- **WHEN** the agent refuses a question with `AGL-REG-0203`
- **THEN** the page says that it waits, sends it again after the time named, and then shows that the agent is working

#### Scenario: Agent goes on refusing, or the tab is hidden
- **WHEN** the agent refuses several tries, or the person has gone to another tab
- **THEN** the page goes on trying after the time named, and does not announce that the agent is working

### Requirement: The page shows that the agent is working
While a question runs, the page SHALL show the time passed, that it usually takes some seconds and at most two minutes, and that closing the page may not stop the cost. Start, answer, ending and failure SHALL be announced, and the time passed SHALL not.

#### Scenario: Question running
- **WHEN** the agent has not replied yet
- **THEN** the page shows these, and the time goes on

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
- **WHEN** the connection is lost, the agent reports a failure, or the page cannot read the reply
- **THEN** the page says so, and that the question may still have cost money

### Requirement: Questions and answers stay on the page
The page SHALL put no question and no answer into an address, a history entry, the browser's storage or the console.

#### Scenario: After an answer
- **WHEN** a question has been answered by the real agent
- **THEN** none of these holds the question or the answer
