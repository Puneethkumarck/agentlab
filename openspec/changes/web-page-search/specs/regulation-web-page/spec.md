## ADDED Requirements

### Requirement: A person can search the provisions
The page SHALL search the provisions held for a few words, in the acts a person chooses, and show each provision found with its pinpoint, the title of its article and its words, in the agent's order and as text. It SHALL say that a search costs nothing, and announce how many provisions were found.

#### Scenario: Provisions found
- **WHEN** a person searches for some words
- **THEN** the page lists the provisions in the agent's order and announces their number

#### Scenario: Marks in a provision
- **WHEN** a provision, a pinpoint or a title holds marks such as `<b>`
- **THEN** the page shows them as they are

#### Scenario: No act chosen
- **WHEN** a person chooses no act
- **THEN** all acts are searched

#### Scenario: Some acts chosen
- **WHEN** a person chooses acts with the form's checkboxes
- **THEN** only those are searched

#### Scenario: Keyboard alone
- **WHEN** a person uses only the keyboard
- **THEN** they can type words, choose an act, search and read the results

#### Scenario: A new search
- **WHEN** a person searches again before the first reply has come
- **THEN** the page shows the result of the newer search only, and sends the older one no more

### Requirement: The page says why a search shows nothing
Blank words and words longer than 400 characters SHALL be refused on the page without a request. Words the agent refuses, no result, an unreachable agent and any other failure SHALL each get a clear message.

#### Scenario: Blank or too long words
- **WHEN** a person searches for blank words, or for more than 400 characters
- **THEN** the page says what to change, moves to the words, takes away what an earlier search found and sends nothing

#### Scenario: Words the agent refuses
- **WHEN** the agent refuses the words
- **THEN** the page says to use fewer words or acts

#### Scenario: Nothing found
- **WHEN** no provision is found
- **THEN** the page says so and suggests other words

#### Scenario: Agent cannot be reached during a search
- **WHEN** the agent does not reply
- **THEN** the page says that it cannot be reached and what to do

### Requirement: The page waits while the laws are being stored
When the agent answers `AGL-REG-0203`, the page SHALL say that the laws are still being loaded and try again after the seconds in `Retry-After`, until it gets another reply. A time that is missing or unreadable SHALL count as five seconds, and none SHALL be shorter than one. This SHALL hold for the search and for the list of acts, with no action by the person.

#### Scenario: Page opened right after a start
- **WHEN** a person opens the page while the real agent is still storing its laws, and the agent then finishes
- **THEN** the page first says that it waits, and then shows the acts without a click

#### Scenario: Search before the laws are stored
- **WHEN** a person searches while the laws are being stored
- **THEN** the page says that it waits, and shows the provisions once the agent has them

#### Scenario: Machine without internet
- **WHEN** the browser reports that it is offline and the agent can be reached
- **THEN** the page still loads the acts and searches

## MODIFIED Requirements

### Requirement: The page says when the acts cannot be shown
When the acts cannot be shown, the page SHALL say so in a sentence that tells the person what to do, and SHALL announce it. It SHALL show the agent's error code when there is one, except while the laws are being stored, which is no failure.

#### Scenario: Agent cannot be reached
- **WHEN** the request for the acts gets no reply
- **THEN** the page says that the agent cannot be reached and to check that it is running

#### Scenario: Agent refuses
- **WHEN** the agent replies with an error and a code other than `AGL-REG-0203`
- **THEN** the page says that the acts could not be loaded, and shows the code

#### Scenario: Reply that the page does not understand
- **WHEN** a reply does not have the shape the page expects
- **THEN** the page says that it did not understand the agent, and shows no part of the reply
