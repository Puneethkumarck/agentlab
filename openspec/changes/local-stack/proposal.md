# Proposal

## Why

Agent 1 can only be run from Gradle against a paid API today, and its telemetry (#12) has nowhere local to go. Issue #13 asks for one `docker compose up` that starts the research assistant, Ollama and Grafana LGTM, all with health checks, so the owner can ask a question for free and see the run as a trace in Grafana (parent spec #1, user story 68).

## What Changes

- A multi-stage `Dockerfile` for the research service, built from the repository root so it can compile `platform-core`, with a `.dockerignore`.
- The research service exposes an actuator readiness probe (`/actuator/health/readiness`) next to `/actuator/health`, both `UP` whichever provider `CHAT_MODEL` picks.
- `compose.yaml` at the repository root with three long-running services (research, Ollama, Grafana LGTM), each with a health check, plus a one-shot service that pulls both pinned Ollama models into a named volume before the research service starts. The stack defaults to `CHAT_MODEL=anthropic` with the owner's `ANTHROPIC_API_KEY` from the environment (the owner's choice, 2026-12-18); `CHAT_MODEL=ollama` switches it to the stack's Ollama with no key. It turns on OTLP export to the LGTM service.
- The research service starts with no OpenAI key: Spring AI 2.1's OpenAI "decision" model, which switches itself on and fails without a key, is switched off. The tests missed this because they set `OPENAI_API_KEY` to an empty string.
- A unit test keeps `compose.yaml` and `application.yml` in step: every long-running service has a health check, every image is pinned, and the models compose pulls are the pinned Ollama primary and fallback IDs.
- The Ollama model stays `qwen3:8b` (fallback `qwen3:4b`) if the in-container spike shows it finishes a run with tool calls; the choice and its measured reason go in the pull request.
- A runbook in `agents/research/README.md`: start the stack, ask a question, find its trace in Grafana (Tempo search by service name, or the trace ID from the run's log line), and stop it.

## Capabilities

### New Capabilities

- `local-stack`: the compose stack that runs agent 1 with a local model and an observability backend, its health checks, and the research service's container image.

### Modified Capabilities

- `research-api`: the service reports its health and readiness through actuator.

## Impact

- New files: `compose.yaml`, `agents/research/Dockerfile`, `.dockerignore`.
- `agents/research`: `application.yml` (health probes), a unit test over the compose file, an integration test of the health endpoints, the README runbook.
- No new Gradle dependencies. No gate starts Docker or a model; the manual run with the stack is recorded in the pull request only.
- Out of scope: a CI job that builds the image, Grafana dashboards and alerts (later spec), Postgres (arrives with the first agent that needs it), GPU passthrough for Ollama.
