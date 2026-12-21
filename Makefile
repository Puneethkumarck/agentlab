.PHONY: fmt fast check frozen-copy disliked

fmt:
	./gradlew spotlessApply

# Decoy provider keys: the build must remove them from every test, so a test that sees one fails
# (ProviderKeysUnsetTest) even where no real key is exported, as in CI. They reach no paid API.
DECOY_KEYS = ANTHROPIC_API_KEY=decoy-not-a-key OPENAI_API_KEY=decoy-not-a-key NVIDIA_API_KEY=decoy-not-a-key

# Testcontainers looks at /var/run/docker.sock or ~/.testcontainers.properties, not at the docker
# context in use, so the tests that start Postgres are told which Docker answers.
DOCKER_SOCKET := $(shell docker context inspect --format '{{.Endpoints.docker.Host}}' 2>/dev/null)
ifneq ($(DOCKER_SOCKET),)
export DOCKER_HOST ?= $(DOCKER_SOCKET)
endif

fast:
	$(DECOY_KEYS) ./gradlew fast

check:
	$(DECOY_KEYS) ./gradlew check

# Lists the team Slack agent's answers with a thumbs down; asks the running agent.
disliked:
	@curl -fsS $${REPODESK_URL:-http://localhost:8082}/actuator/disliked

# Saves this repository with its issues, pull requests and CI runs for the team Slack agent's evals
# (agents/repodesk/evals/README.md). It reads GitHub through the MCP server compose.yaml pins.
frozen-copy:
	@server=$$(docker compose run --detach --rm --publish 127.0.0.1:8090:8082 github-mcp) && \
	  trap "docker stop $$server > /dev/null" EXIT && \
	  ./gradlew -q :agents:repodesk:frozenCopy
