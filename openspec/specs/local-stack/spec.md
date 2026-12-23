# local-stack Specification

## Purpose

The local stack runs agent 1 with one `docker compose up`: the research service and Grafana LGTM, health-checked, on Claude by default with NVIDIA's free API as an opt-in, so a question asked locally can be followed as a trace in Grafana.

## Requirements

### Requirement: Every service has a health check
Each service of the stack SHALL declare a health check, except GitHub's MCP server, whose image holds only the server's binary and nothing that could ask it. The research service's check SHALL ask its actuator readiness endpoint; Grafana LGTM's SHALL run the health script its image ships. No service SHALL wait for GitHub's MCP server: the team Slack agent connects to it at the first question that needs it.

#### Scenario: Health checks declared
- **WHEN** the compose file is read
- **THEN** research's check requests `/actuator/health/readiness`, LGTM's runs `/otel-lgtm/docker/healthcheck.sh`, and GitHub's MCP server is the only service without a check

#### Scenario: Stack status
- **WHEN** the stack has started
- **THEN** `docker compose ps` shows research and Grafana LGTM as `healthy`

### Requirement: Claude by default, NVIDIA as an option
The stack SHALL run the research service on Anthropic with the owner's `ANTHROPIC_API_KEY` from the environment unless the owner sets `CHAT_MODEL`. `CHAT_MODEL=openai` SHALL switch it to NVIDIA's OpenAI-compatible API with the owner's `NVIDIA_API_KEY`. Keys SHALL come only from the environment, and no other OpenAI-compatible key from the owner's shell SHALL reach the service.

#### Scenario: Default provider in the stack
- **WHEN** the stack starts with `ANTHROPIC_API_KEY` set and without `CHAT_MODEL`
- **THEN** the research service answers with `claude-opus-5-5`

#### Scenario: NVIDIA in the stack
- **WHEN** the stack starts with `CHAT_MODEL=openai` and `NVIDIA_API_KEY` set
- **THEN** the research service answers through NVIDIA's API with its pinned NVIDIA model

#### Scenario: Shell OpenAI key not forwarded
- **WHEN** the compose file is read
- **THEN** the research service's environment is exactly the provider choice, the Anthropic key, `NVIDIA_API_KEY` as the OpenAI-compatible key, the `nvidia` profile and the OTLP settings

### Requirement: Pinned images
Every image the stack uses, including the images the research Dockerfile builds from, SHALL be pinned to a version tag, never `latest` or no tag.

#### Scenario: No floating tags
- **WHEN** the compose file and the research Dockerfile are read
- **THEN** every pulled image and every Dockerfile `FROM` or `COPY --from` image has an explicit version tag other than `latest`

### Requirement: A local run shows up in Grafana
The stack SHALL export the research service's traces, payload log records and metrics over OTLP to Grafana LGTM, so a question asked locally can be found in Grafana as one trace with its model and tool spans, and its payload records in the logs.

#### Scenario: Question traced locally
- **WHEN** the owner asks a question through the stack's research service
- **THEN** Grafana's Tempo data source shows a trace for service `research` with the `research run` span and its `chat` and `execute_tool` children, and Loki holds the run's payload log records

### Requirement: Runbook
The research assistant's README SHALL hold a runbook: how to start and stop the stack, how to ask a question, how to find the run's trace in Grafana, and how to switch the stack to NVIDIA.

#### Scenario: Runbook present
- **WHEN** the owner reads `agents/research/README.md`
- **THEN** it gives the commands to start the stack, ask a question, find the trace in Grafana, switch to NVIDIA and stop the stack

### Requirement: One command starts every agent
One `docker compose up` from the repository root SHALL build the agents' images and start the research service, the news desk, the team Slack agent, the regulation assistant, the study coach, GitHub's MCP server, Postgres and Grafana LGTM. Each agent SHALL start only once Grafana LGTM reports healthy, and every agent but the research service only once Postgres does too.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** every agent's image is built, every service with a health check reports healthy, and GitHub's MCP server is running

#### Scenario: Only these services
- **WHEN** the compose file is read
- **THEN** it defines exactly the research, news desk, team Slack agent, regulation assistant, study coach, GitHub MCP server, Postgres and Grafana LGTM services, and each agent depends only on Grafana LGTM being healthy, every agent but the research service on Postgres too

### Requirement: The news desk reads the fixture days or a corpus
The stack's news desk SHALL read the fixture days, or the captures of the corpus folder that `NEWSDESK_CORPUS_DIR` names, mounted read-only. It SHALL have a host port of its own, a readiness health check and images pinned by tag and digest. Its environment SHALL hold only the Anthropic key, its Slack settings, the corpus folder, the host and password of Postgres and the OTLP settings. Its README SHALL say how to ask for a digest.

#### Scenario: Compose file
- **WHEN** the compose file and the news desk's Dockerfile are read
- **THEN** the news desk's check asks `/actuator/health/readiness`, its environment is exactly the Anthropic key, its Slack tokens and channel, the corpus folder inside the container, Postgres's host and password and the OTLP settings, and every image has a version tag other than `latest`

#### Scenario: Digest in the stack
- **WHEN** the owner asks the stack's news desk for 2026-02-03 without naming a corpus
- **THEN** it answers `NOT_FOUND` from the fixture days, without a model call

#### Scenario: New capture
- **WHEN** a capture lands in the named corpus folder
- **THEN** the news desk reads it without a restart

#### Scenario: Folder that does not exist
- **WHEN** `NEWSDESK_CORPUS_DIR` names a folder without captures
- **THEN** the news desk does not start, and Docker names the folder

### Requirement: The team Slack agent runs with the tokens from the shell
The stack's team Slack agent SHALL take its two Slack tokens, its GitHub token, the Anthropic key and the TypeSafe key from the environment, have a readiness health check and a host port of its own, and hold only those, the address of GitHub's MCP server, the repository it reads, the host and password of Postgres and the OTLP settings in its environment. Its image SHALL be built from images pinned by tag and digest. It SHALL report healthy without tokens and keys. Its README SHALL say how to start it, and which scopes and events the Slack app needs.

#### Scenario: Compose file
- **WHEN** the compose file and the agent's Dockerfile are read
- **THEN** the check asks `/actuator/health/readiness`, the environment is exactly the Slack tokens, the GitHub token, the Anthropic key, the TypeSafe key, the server's address, the repository, Postgres's host and password and the OTLP settings, and every image has a version tag other than `latest`

### Requirement: The news desk takes Slack settings of its own
The stack's news desk SHALL take its two Slack tokens and its channel from the shell under names of their own, apart from the team Slack agent's, and SHALL start without them. Its README SHALL say, step by step, how to set up Slack and the corpus.

#### Scenario: Without Slack settings
- **WHEN** the stack starts without them
- **THEN** the news desk reports healthy and its log names the missing settings
