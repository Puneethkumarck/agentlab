## REMOVED Requirements

### Requirement: One command starts the stack
**Reason**: It fixes the stack at exactly two services, and the news desk joins it.
**Migration**: Replaced by "One command starts every agent".

## ADDED Requirements

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** both agents' images are built and every service reports healthy

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy

### Requirement: The news desk runs on the fixture days
The stack's news desk SHALL read the fixture days kept in its image, on a host port of its own, with a readiness health check, its images pinned by tag and digest, and only the Anthropic key and the OTLP settings in its environment. Its README SHALL say how to ask for a digest.

#### Scenario: Compose file
- **WHEN** the compose file and the news desk's Dockerfile are read
- **THEN** the news desk's check asks `/actuator/health/readiness`, its environment is exactly the Anthropic key and the OTLP settings, and every image has a version tag other than `latest`

#### Scenario: Digest in the stack
- **WHEN** the owner asks the stack's news desk for 2026-02-03
- **THEN** it answers `NOT_FOUND` from the fixture days, without a model call
