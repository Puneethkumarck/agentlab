## MODIFIED Requirements

### Requirement: The page lists the acts
The page SHALL list the acts that `GET /v1/acts` returns, grouped under a heading for each jurisdiction, the jurisdictions and the acts of each in the agent's order, each act with its title, short name, identifier, version date, number of provisions, licence, origin and notice, and the later amendments its text lacks when there are any. An origin SHALL be a link only when it starts with `http://` or `https://`. Everything from the agent SHALL be shown as text.

#### Scenario: Acts held
- **WHEN** the page is open and the agent has replied
- **THEN** each act shows its title, short name, identifier, version date, number of provisions, licence and a link to its origin, its notice stands with it, and the number of acts is announced

#### Scenario: No act held
- **WHEN** the agent replies with an empty list
- **THEN** the page says that 0 acts are held

#### Scenario: Origin that is no web address
- **WHEN** an act's origin is `javascript:alert(1)`
- **THEN** it is shown as text and is not a link

#### Scenario: Marks in a title
- **WHEN** a title holds `<b>`
- **THEN** the page shows those characters

#### Scenario: While the agent has not replied
- **WHEN** the request for the acts is under way
- **THEN** the page says that the acts are being loaded, and a screen reader is told

#### Scenario: Acts of several jurisdictions
- **WHEN** the acts held are of two jurisdictions
- **THEN** each jurisdiction is a heading with its acts below it

#### Scenario: Amendments missing
- **WHEN** an act's text lacks later amendments
- **THEN** they are listed with the act

### Requirement: The answer stands beside the law
The page SHALL show each claim with all its citations, each with pinpoint and words, and the jurisdictions the claim is about, in words; the acts cited with version date, origin, jurisdiction, notice and the later amendments their text lacks; the agent's notice; and the run's ID. Text SHALL be shown as text, and an origin as a link only when it is a web address.

#### Scenario: Answer
- **WHEN** the agent answers
- **THEN** the page shows the question asked, each claim with its jurisdictions beside the words of every provision it cites, the acts with their notices, the agent's notice and the run's ID

#### Scenario: Marks in an answer
- **WHEN** a claim or a provision holds marks such as `<b>`, or an act's origin is no web address
- **THEN** the page shows them as they are, without a link

#### Scenario: No answer
- **WHEN** a run ends without an answer, or a question fails
- **THEN** the page says so in a sentence with the code

#### Scenario: Failure that may have cost money
- **WHEN** the connection is lost, the agent reports a failure after a model may have been asked, or the page cannot read the reply
- **THEN** the page says so, and that the question may still have cost money

### Requirement: A person can search the provisions
The page SHALL search the provisions held for a few words, in the acts a person chooses, and show each provision found with its pinpoint, its jurisdiction, the title of its article and its words, in the agent's order and as text. It SHALL say that a search costs nothing, and announce how many provisions were found.

#### Scenario: Provisions found
- **WHEN** a person searches for some words
- **THEN** the page lists the provisions in the agent's order, each with its jurisdiction, and announces their number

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
