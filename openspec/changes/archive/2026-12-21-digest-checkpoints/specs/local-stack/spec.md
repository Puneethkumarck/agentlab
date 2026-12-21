## MODIFIED Requirements

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk, the team Slack agent, GitHub's MCP server, Postgres and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy, and the news desk and the team Slack agent only once Postgres does too.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** every agent's image is built, every service with a health check reports healthy, and GitHub's MCP server is running

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk, team Slack agent, GitHub MCP server, Postgres and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy, the news desk and the team Slack agent on Postgres too

### Requirement: The news desk runs on the fixture days
The stack's news desk SHALL read the fixture days kept in its image, on a host port of its own, with a readiness health check, its images pinned by tag and digest, and only the Anthropic key, the host and password of Postgres and the OTLP settings in its environment. Its README SHALL say how to ask for a digest.

#### Scenario: Compose file
- **WHEN** the compose file and the news desk's Dockerfile are read
- **THEN** the news desk's check asks `/actuator/health/readiness`, its environment is exactly the Anthropic key, Postgres's host and password and the OTLP settings, and every image has a version tag other than `latest`

#### Scenario: Digest in the stack
- **WHEN** the owner asks the stack's news desk for 2026-02-03
- **THEN** it answers `NOT_FOUND` from the fixture days, without a model call
