# coach-course Specification

## MODIFIED Requirements

### Requirement: The study coach runs in the local stack
The stack SHALL run the study coach on host port 8084, on loopback only, with a readiness health check, its images pinned by tag and digest, and only the Anthropic key, the host and password of Postgres and the OTLP settings in its environment. It SHALL start without a key, and show its course. It SHALL start once Grafana LGTM and Postgres report healthy. Its README SHALL say how to ask for the course.

#### Scenario: Started with the stack
- **WHEN** the stack is started
- **THEN** the study coach reports healthy and lists its concepts on port 8084

#### Scenario: No key
- **WHEN** the study coach is started without an Anthropic key
- **THEN** it starts and lists its concepts
