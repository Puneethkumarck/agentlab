## MODIFIED Requirements

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk, the team Slack agent, the regulation assistant, the study coach, GitHub's MCP server, Postgres and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy, and every agent but the research service only once Postgres does too.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** every agent's image is built, every service with a health check reports healthy, and GitHub's MCP server is running

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk, team Slack agent, regulation assistant, study coach, GitHub MCP server, Postgres and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy, every agent but the research service on Postgres too
