## ADDED Requirements

### Requirement: Eval runs are whole
The eval SHALL send every digest request fresh, so a checkpoint never shortens its cost or latency. It SHALL use the same checkpoint store as the API, in a Postgres of its own that it starts and stops.

#### Scenario: Earlier unfinished run
- **WHEN** a day is run again after the fallback model answered it
- **THEN** every stage calls the model
