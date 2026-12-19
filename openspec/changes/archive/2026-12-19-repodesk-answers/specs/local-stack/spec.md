## MODIFIED Requirements

### Requirement: Every service has a health check
Each service of the stack SHALL declare a health check, except GitHub's MCP server, whose image holds only the server's binary and nothing that could ask it. The research service's check SHALL ask its actuator readiness endpoint; Grafana LGTM's SHALL run the health script its image ships. No service SHALL wait for GitHub's MCP server: the team Slack agent connects to it at the first question that needs it.

#### Scenario: Health checks declared
- **WHEN** the compose file is read
- **THEN** research's check requests `/actuator/health/readiness`, LGTM's runs `/otel-lgtm/docker/healthcheck.sh`, and GitHub's MCP server is the only service without a check

#### Scenario: Stack status
- **WHEN** the stack has started
- **THEN** `docker compose ps` shows research and Grafana LGTM as `healthy`

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk, the team Slack agent, GitHub's MCP server and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** every agent's image is built, every service with a health check reports healthy, and GitHub's MCP server is running

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk, team Slack agent, GitHub MCP server and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy

### Requirement: The team Slack agent runs with the tokens from the shell
The stack's team Slack agent SHALL take its two Slack tokens, its GitHub token and the Anthropic key from the environment, have a readiness health check and a host port of its own, and hold only those, the address of GitHub's MCP server, the repository it reads and the OTLP settings in its environment. Its image SHALL be built from images pinned by tag and digest. It SHALL report healthy without tokens. Its README SHALL say how to start it, and which scopes and events the Slack app needs.

#### Scenario: Compose file
- **WHEN** the compose file and the agent's Dockerfile are read
- **THEN** the check asks `/actuator/health/readiness`, the environment is exactly the Slack tokens, the GitHub token, the Anthropic key, the server's address, the repository and the OTLP settings, and every image has a version tag other than `latest`
