## ADDED Requirements

### Requirement: Recordings hold whole runs
The recording task SHALL send every digest request fresh, and use the same checkpoint store as the API, in a Postgres of its own that it starts and stops.

#### Scenario: Earlier unfinished run
- **WHEN** a scenario is recorded after an unfinished run of the same day and variant
- **THEN** every stage calls the model
