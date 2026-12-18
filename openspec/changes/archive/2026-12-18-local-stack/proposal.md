# Proposal

## Why

Agent 1 can only be run from Gradle, and its telemetry (#12) has nowhere local to go. Issue #13 asks for one `docker compose up` that starts the research assistant and Grafana LGTM with health checks, so the owner can ask a question and see the run as a trace in Grafana (parent spec #1, user story 68).

The issue first asked for Ollama in the stack. A spike showed Ollama in Docker on macOS runs CPU-only, and one question on `qwen3:8b` did not finish in 5 minutes. The owner dropped Ollama from the stack (2026-12-18): the stack runs on Claude, and NVIDIA's free OpenAI-compatible API is an opt-in option. Issue #13 and spec #1 were updated to match.

## What Changes

- A multi-stage `Dockerfile` for the research service, built from the repository root so it can compile `platform-core`, with a `.dockerignore`; the boot jar gets a fixed name so the Dockerfile does not repeat the version.
- The research service's `/actuator/health` and readiness probe are pinned by tests, on every provider.
- The research service starts with no OpenAI key when the provider is Anthropic or Ollama: Spring AI 2.1's OpenAI "decision" model, on by default and failing without a key, is switched off. The tests missed it because they set `OPENAI_API_KEY` to an empty string.
- An `nvidia` Spring profile points the OpenAI-compatible provider at NVIDIA's API, with pinned model IDs (`qwen/qwen4-35b-a3b`, fallback `nvidia/nemotron-3.5-lightning-30b-a3b`) and zero prices, all in one file.
- `compose.yaml` at the repository root: the research service and Grafana LGTM, each with a health check, ports on `127.0.0.1`. Claude by default with `ANTHROPIC_API_KEY`; `CHAT_MODEL=openai` uses NVIDIA with `NVIDIA_API_KEY`, the only key the stack passes to the OpenAI-compatible client.
- A unit test keeps `compose.yaml`, the Dockerfile and the `nvidia` profile in step: the two services, their health checks, pinned images, the exact research environment and dependencies.
- A runbook in `agents/research/README.md`.

## Capabilities

### New Capabilities

- `local-stack`: the compose stack that runs agent 1 with an observability backend, its health checks, its provider choice, and the research service's container image.

### Modified Capabilities

- `research-api`: health endpoints; no beans for unused providers; provider selection gains the NVIDIA-backed OpenAI-compatible provider under the `nvidia` profile.

## Impact

- New files: `compose.yaml`, `.dockerignore`, `agents/research/Dockerfile`, `agents/research/src/main/resources/application-nvidia.yml`.
- `agents/research`: `application.yml` (`spring.ai.model.decision: none`), `build.gradle` (boot jar name, test inputs, `jackson-dataformat-yaml` for tests from the version catalog), unit and integration tests, the README runbook.
- No gate starts Docker or calls a model; the manual run with the stack is recorded in the pull request only.
- Out of scope: Ollama in the stack, a CI job that builds the image, Grafana dashboards and alerts (later spec), Postgres.
