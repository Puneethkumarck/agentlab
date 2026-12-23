## ADDED Requirements

### Requirement: Reads wait until the laws are stored
Until the agent reports ready, `POST /v1/searches` and `GET /v1/acts` SHALL be refused as a question is: with 503 `AGL-REG-0203`, the header `Retry-After: 5` and the message that the laws are still being loaded and to try again shortly. This SHALL also hold while a stored corpus is being replaced. A search with invalid fields SHALL still get 400 `AGL-REG-0003`. The refusal SHALL be logged as information, not as an error.

#### Scenario: First start
- **WHEN** a search or a request for the acts arrives while the database holds no laws yet
- **THEN** the reply is 503 `AGL-REG-0203` with `Retry-After: 5`

#### Scenario: Corpus being replaced
- **WHEN** the agent starts with other acts than the stored ones, and a search or a request for the acts arrives before they are stored
- **THEN** the reply is 503 `AGL-REG-0203`, and nothing of the earlier acts is returned

#### Scenario: Laws stored
- **WHEN** the same search and the same request are sent once the agent reports ready
- **THEN** the search finds provisions and the acts are listed

#### Scenario: Blank search
- **WHEN** a search without words arrives before the laws are stored
- **THEN** the reply is 400 `AGL-REG-0003`
