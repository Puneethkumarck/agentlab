# Design

## Context

See proposal.md for why. The research service already has the actuator starter, OTLP export behind `AGENTLAB_OTLP_ENABLED` and `OTEL_EXPORTER_OTLP_ENDPOINT` (#12), and the Anthropic, Ollama and OpenAI starters, with `CHAT_MODEL` choosing the chat model and `research.model.ids.ollama` pinned to `qwen3:8b` (fallback `qwen3:4b`). Nothing in the repo builds an image or a compose stack; `infra/` is empty.

Found in a spike (2026-12-18), with the service jar in `eclipse-temurin:25-jre-noble` and Ollama in `ollama/ollama:0.40.23`:

- With `OPENAI_API_KEY` absent, the service does not start: Spring AI 2.1's `OpenAiDecisionAutoConfiguration` is on when `spring.ai.model.decision` is missing and throws "At least one credential source must be specified". The tests set `OPENAI_API_KEY=''`, which counts as a credential, so no test saw it. With `spring.ai.model.decision=none` the service starts.
- Boot 4.2 already exposes `/actuator/health` with `liveness` and `readiness` groups; both answer `UP` on Ollama without a model call.
- Neither the Ollama nor the Temurin image has `curl` or `wget`; both have `bash`. `grafana/otel-lgtm:0.43.0` has its own `HEALTHCHECK` (`/otel-lgtm/docker/healthcheck.sh`).
- The host's own Ollama already listens on 11434.

## Goals / Non-Goals

**Goals:** one `docker compose up` that builds and starts the research service, Ollama and Grafana LGTM, each healthy; Anthropic by default, Ollama by `CHAT_MODEL=ollama`; a run visible in Grafana; checks in the fast gate that keep compose and config in step.

**Non-Goals:** a CI job that builds the image or starts the stack; Grafana dashboards; GPU access for the containerised Ollama; removing the OpenAI starter (the owner keeps the OpenAI-compatible option).

## Decisions

- **Anthropic by default** (owner's choice, 2026-12-18). Compose passes `CHAT_MODEL=${CHAT_MODEL:-anthropic}` and `ANTHROPIC_API_KEY=${ANTHROPIC_API_KEY:-}` from the owner's shell; no key is written to any file. `CHAT_MODEL=ollama docker compose up` runs free on the stack's Ollama.
- **`spring.ai.model.decision: none`** in `application.yml`, beside the other unused model types already set to `none`. Test first: an integration test under `CHAT_MODEL=ollama` asserting the context holds no `OpenAiDecisionModel` bean (it holds one today, because of the empty key the tests set).
- **Health endpoints** need no new config; an integration test pins `/actuator/health` and `/actuator/health/readiness` at 200 `UP` on the default provider and on Ollama, so a Boot upgrade that drops the readiness group fails the gate, not the stack.
- **Image: a multi-stage `agents/research/Dockerfile`, built with the repository root as context.** Stage one, `eclipse-temurin:25-jdk-noble`, runs `./gradlew :agents:research:bootJar` with a BuildKit cache mount on `/root/.gradle`, then extracts the jar with `java -Djarmode=tools -jar … extract --layers --launcher`. Stage two, `eclipse-temurin:25-jre-noble`, copies the four layers and runs as a non-root user. Building in Docker keeps it to one `docker compose up` from a fresh clone; buildpacks (`bootBuildImage`) were rejected because compose cannot call them and they add a builder download. `.dockerignore` keeps `build/`, `.gradle/`, `.git/` and the docs out of the context.
- **`compose.yaml` at the repository root**, so `docker compose up` needs no `-f`:
  - `lgtm`: `grafana/otel-lgtm:0.43.0`, its image's own health check written out in compose (so it is visible and tested), Grafana published on `127.0.0.1:3000`.
  - `ollama`: `ollama/ollama:0.40.23`, models in the named volume `ollama-models`, health check `ollama list`, port not published (the host's Ollama holds 11434; the service reaches it as `http://ollama:11434`).
  - `ollama-models`: one-shot, same image, `OLLAMA_HOST=ollama:11434`, runs `ollama pull` for the primary and fallback models, after `ollama` is healthy. A pulled model is skipped quickly on later runs.
  - `research`: built from the Dockerfile, published on `127.0.0.1:8080`, `depends_on` `lgtm` and `ollama` healthy and `ollama-models` completed successfully, so a switch to Ollama never meets a missing model. Environment: `CHAT_MODEL`, `ANTHROPIC_API_KEY`, `AGENTLAB_OTLP_ENABLED=true`, `OTEL_EXPORTER_OTLP_ENDPOINT=http://lgtm:4318`, `SPRING_AI_OLLAMA_BASE_URL=http://ollama:11434`. Health check: a `bash` `/dev/tcp` GET of `/actuator/health/readiness` that requires `"status":"UP"`, since the image has no `curl`.
  - Every port binds to `127.0.0.1` only.
- **`LocalStackComposeTest`** (unit test in `agents/research`, fast gate) parses `compose.yaml`, `agents/research/Dockerfile` and `application.yml` with Jackson YAML, and asserts: the three long-running services declare a health check; every `image:` and `FROM` has a version tag other than `latest`; the models `ollama-models` pulls equal `research.model.ids.ollama` and `research.model.fallback-ids.ollama`; the research service's default `CHAT_MODEL` is `anthropic` and OTLP points at the `lgtm` service. This is what keeps the stack from drifting when a model ID or image changes.
- **Finding the trace.** The response carries no trace ID. The runbook finds the trace in Grafana → Explore → Tempo, searching service name `research` (newest first), or takes the trace ID from the `run_summary` log line (`docker compose logs research | grep run_summary`, the ID is in the log pattern's bracket) and pastes it into Tempo; the payload records are in Loki under the same trace ID (ADR 0002).
- **Ollama model: `qwen3:8b` stays pinned (fallback `qwen3:4b`).** It is a tool-calling model already pinned and tested (`OllamaChatModelIntegrationTest`, `OllamaResilienceIntegrationTest`). The spike showed the containerised Ollama on macOS runs it CPU-only with a 4096-token context, and one research question did not finish in 5 minutes. The owner chose (2026-12-18) to keep Ollama in the stack as specified, record only the Claude run, and move the Ollama timing (context length, thinking, host GPU) to a follow-up issue.
- **Manual run, last task.** With the stack up on the default provider (the paid key from `~/.config/agentlab/anthropic-key`), ask one question, record the question, outcome, trace ID and a screenshot of the Grafana trace for the pull request. Under `CHAT_MODEL=ollama` only the startup and health are checked. Not part of any gate. Rerun if a review fix changes the image or compose file.

## Risks / Trade-offs

- [The in-Docker Gradle build is slow the first time (dependencies, toolchain)] → the BuildKit cache mount makes rebuilds incremental; the image is built once per change.
- [Ollama in Docker on macOS is CPU-only and slow] → acceptable for the free path; runs on Claude by default. The runbook says so.
- [The research service waits for about 7.7 GB of model downloads on the first `docker compose up`, even on Anthropic] → one-time, kept in the named volume; the price of a switch to Ollama that always works.
- [Spring AI turns on another model type by default in a later version] → the `OpenAiDecisionModel` test only covers this one; the integration test of the Ollama context without keys catches any startup failure under the test's empty keys, but not under absent keys. Recorded as a learning.
