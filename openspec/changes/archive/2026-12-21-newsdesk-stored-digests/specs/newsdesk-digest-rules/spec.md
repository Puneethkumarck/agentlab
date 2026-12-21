## ADDED Requirements

### Requirement: A returned stored digest is traced, not counted
Returning a stored result SHALL have a span of its own in the request's trace, which names the variant, the outcome, the run that built it and when, and carries no cost. It SHALL NOT count in any run metric and SHALL write no summary line.

#### Scenario: Asked again
- **WHEN** a client gets a stored digest
- **THEN** the trace has the span `newsdesk stored digest` with the building run's ID and no run span, and the number of runs stays the same
