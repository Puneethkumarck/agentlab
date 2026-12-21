## MODIFIED Requirements

### Requirement: The database belongs to the agent that needs it
Flyway SHALL create the table from the module's own location, in a schema and with a history table of its own. Access SHALL use jOOQ. An agent without a database SHALL start without one. `docker compose` SHALL start Postgres with the news desk and the team Slack agent and keep its data when the containers are replaced.

#### Scenario: Another owner in the same database
- **WHEN** another set of migrations with its own schema runs in the same database
- **THEN** both sets are applied, each with its own history

#### Scenario: Agents without a database
- **WHEN** the research assistant starts
- **THEN** it needs no database
