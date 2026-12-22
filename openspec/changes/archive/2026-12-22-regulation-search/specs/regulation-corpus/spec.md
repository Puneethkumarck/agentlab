## MODIFIED Requirements

### Requirement: The corpus is stored once and kept current
At startup, before it reports ready, the agent SHALL store the acts in its own Postgres schema when the stored corpus differs from the folder's files, manifest, the parser's version, the embedding model or the way provisions are split for search, replacing the old one in one transaction. When nothing differs it SHALL leave the tables alone. Agents that start together SHALL store it once. A failure SHALL leave the earlier corpus in place.

#### Scenario: Second start
- **WHEN** the agent starts again with the same corpus
- **THEN** nothing is stored

#### Scenario: Act replaced
- **WHEN** the agent starts with another version of an act
- **THEN** only the new version's provisions are stored

#### Scenario: Two at once
- **WHEN** two agents load the same new corpus at the same time
- **THEN** one stores it, and the other finds it stored

#### Scenario: Loading fails halfway
- **WHEN** storing a new corpus fails
- **THEN** the earlier corpus is still complete

#### Scenario: Other embedding model
- **WHEN** the agent starts with another embedding model
- **THEN** the corpus is stored again with new vectors
