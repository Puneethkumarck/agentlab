## MODIFIED Requirements

### Requirement: The team Slack agent runs with the tokens from the shell
The stack's team Slack agent SHALL take its two Slack tokens, its GitHub token, the Anthropic key and the TypeSafe key from the environment, have a readiness health check and a host port of its own, and hold only those, the address of GitHub's MCP server, the repository it reads and the OTLP settings in its environment. Its image SHALL be built from images pinned by tag and digest. It SHALL report healthy without tokens and keys. Its README SHALL say how to start it, and which scopes and events the Slack app needs.

#### Scenario: Compose file
- **WHEN** the compose file and the agent's Dockerfile are read
- **THEN** the check asks `/actuator/health/readiness`, the environment is exactly the Slack tokens, the GitHub token, the Anthropic key, the TypeSafe key, the server's address, the repository and the OTLP settings, and every image has a version tag other than `latest`
