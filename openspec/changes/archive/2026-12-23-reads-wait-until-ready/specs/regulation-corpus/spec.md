## ADDED Requirements

### Requirement: Reads wait until the laws are stored
Until the agent reports ready, `POST /v1/searches` and `GET /v1/acts` SHALL be refused as a question is: with 503 `AGL-REG-0203`, the header `Retry-After: 5` and the message that the laws are still being loaded and to try again shortly. This SHALL also hold while a stored corpus is being replaced. A search with words or acts that `AGL-REG-0003` refuses SHALL still get its 400. An act that is not held SHALL get the 503, since that cannot be known yet. The refusal SHALL be logged as information, not as an error.

#### Scenario: First start
- **WHEN** a search or a request for the acts arrives while the database holds no laws yet
- **THEN** the reply is 503 `AGL-REG-0203` with `Retry-After: 5`

#### Scenario: Corpus being replaced
- **WHEN** the agent starts with other acts than the stored ones, and a search or a request for the acts arrives before they are stored
- **THEN** the reply is 503 `AGL-REG-0203`, and nothing of the earlier acts is returned

#### Scenario: Laws stored
- **WHEN** the same search and the same request are sent once the agent reports ready
- **THEN** the search finds provisions and the acts are listed

#### Scenario: Invalid search
- **WHEN** a search without words, or with more than the embedding model reads, arrives before the laws are stored
- **THEN** the reply is 400 `AGL-REG-0003`

## MODIFIED Requirements

### Requirement: A caller sees which acts are held
Once the laws are stored, `GET /v1/acts` SHALL list each act held, in the manifest's order, with its key, short name, title, identifier, version date, origin, licence and number of provisions, and a notice that consolidated EU texts have no legal effect and that only the Official Journal is authentic. A failure SHALL be an API error with an `AGL-REG` code.

#### Scenario: Acts listed
- **WHEN** a caller asks for the acts
- **THEN** the reply lists them with version date and number of provisions, and carries the notice

#### Scenario: Database down
- **WHEN** Postgres cannot be reached
- **THEN** the reply is status 500 with `AGL-REG-0004` and no internal detail
