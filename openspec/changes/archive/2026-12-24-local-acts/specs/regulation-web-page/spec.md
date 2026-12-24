## MODIFIED Requirements

### Requirement: The page lists the acts
The page SHALL list the acts that `GET /v1/acts` returns, grouped under a heading for each jurisdiction, the jurisdictions and the acts of each in the agent's order, each act with its title, short name, identifier, version date, number of provisions, licence, origin and notice, and the later amendments its text lacks when there are any. An act held on this machine only SHALL be marked as such. The acts not present SHALL be listed after those held, under a heading of their own, each with its title, jurisdiction, licence and origin, and SHALL NOT be counted as held or offered for a question or a search. An origin SHALL be a link only when it starts with `http://` or `https://`. Everything from the agent SHALL be shown as text.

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

#### Scenario: Local act
- **WHEN** an act is held on this machine only
- **THEN** the page says so with the act, and says nothing of the kind with the others

#### Scenario: Acts not present
- **WHEN** the agent names acts that are not present here
- **THEN** the page lists them under a heading of their own with title, jurisdiction, licence and origin, and does not count them as held

#### Scenario: No act missing
- **WHEN** every act is held
- **THEN** the page shows no such heading
