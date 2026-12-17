## ADDED Requirements

### Requirement: One command starts the stack
One `docker compose up` from the repository root SHALL build the research service's image and start the research service, Ollama and Grafana LGTM. The research service SHALL start only once Ollama and Grafana LGTM report healthy and both pinned Ollama models (primary and fallback) are present in Ollama.

#### Scenario: Stack from a clean checkout
- **WHEN** the owner runs `docker compose up` in a fresh clone with no image built
- **THEN** the research image is built, both pinned Ollama models are pulled, and all three services report healthy

#### Scenario: Models kept between runs
- **WHEN** the stack is stopped with `docker compose down` and started again
- **THEN** the Ollama models are not downloaded again

### Requirement: Every service has a health check
Each long-running service of the stack (research, Ollama, Grafana LGTM) SHALL declare a health check. The research service's check SHALL use its actuator readiness endpoint; Ollama's check SHALL pass only when the server answers.

#### Scenario: Health checks declared
- **WHEN** the compose file is read
- **THEN** each of the three long-running services declares a health check

#### Scenario: Stack status
- **WHEN** the stack has started
- **THEN** `docker compose ps` shows research, Ollama and Grafana LGTM as `healthy`

### Requirement: Provider in the stack
The stack SHALL run the research service on Anthropic (`CHAT_MODEL=anthropic`) with the owner's `ANTHROPIC_API_KEY` from the environment unless the owner sets `CHAT_MODEL`, and `CHAT_MODEL=ollama` SHALL switch it to the stack's Ollama with no API key. The key SHALL come only from the environment, never from a committed file. The service SHALL start whichever provider is selected, with no key for a provider it does not use. The Ollama models the stack pulls SHALL be the pinned primary and fallback Ollama IDs of the research service's configuration, so the two cannot drift apart.

#### Scenario: Default provider in the stack
- **WHEN** the stack starts with `ANTHROPIC_API_KEY` set and without `CHAT_MODEL`
- **THEN** the research service answers with `claude-opus-5-5`

#### Scenario: Local model in the stack
- **WHEN** the stack starts with `CHAT_MODEL=ollama` and no API key
- **THEN** the research service starts and answers with the pinned Ollama model

#### Scenario: Pulled models match the pinned IDs
- **WHEN** the compose file and the research service's configuration are read
- **THEN** the models the compose file pulls are exactly the pinned Ollama primary and fallback model IDs

### Requirement: Pinned images
Every image the stack uses, including the base images of the research service's image, SHALL be pinned to a version tag, never `latest` or no tag.

#### Scenario: No floating tags
- **WHEN** the compose file and the research Dockerfile are read
- **THEN** every image reference has an explicit version tag other than `latest`

### Requirement: A local run shows up in Grafana
The stack SHALL export the research service's traces, payload log records and metrics over OTLP to Grafana LGTM, so a question asked locally can be found in Grafana as one trace with its model and tool spans, and its payload records in the logs.

#### Scenario: Question traced locally
- **WHEN** the owner asks a question through the stack's research service
- **THEN** Grafana's Tempo data source shows a trace for service `research` with the `research run` span and its `chat` and `execute_tool` children, and Loki holds the run's payload log records

### Requirement: Runbook
The research assistant's README SHALL hold a runbook: how to start and stop the stack, how to ask a question, how to find the run's trace in Grafana, and how to switch the stack to another provider.

#### Scenario: Runbook present
- **WHEN** the owner reads `agents/research/README.md`
- **THEN** it gives the commands to start the stack, ask a question, find the trace in Grafana and stop the stack
