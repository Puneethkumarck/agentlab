## MODIFIED Requirements

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk, the team Slack agent and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** every agent's image is built and every service reports healthy

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk, team Slack agent and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy

## ADDED Requirements

### Requirement: The team Slack agent runs with the tokens from the shell
The stack's team Slack agent SHALL take its two Slack tokens from the environment, have a readiness health check and a host port of its own, and hold only the Slack tokens and the OTLP settings in its environment. Its image SHALL be built from images pinned by tag and digest. It SHALL report healthy without tokens. Its README SHALL say how to start it, and which scopes and events the Slack app needs.

#### Scenario: Compose file
- **WHEN** the compose file and the agent's Dockerfile are read
- **THEN** the check asks `/actuator/health/readiness`, the environment is exactly the Slack tokens and the OTLP settings, and every image has a version tag other than `latest`
