# Design

## Context

See proposal.md for why. The research service already has the actuator starter, OTLP export behind `AGENTLAB_OTLP_ENABLED` and `OTEL_EXPORTER_OTLP_ENDPOINT` (#12), and the Anthropic, Ollama and OpenAI starters, with `CHAT_MODEL` choosing the chat model. The `openai` provider had no pinned model ID, so it failed at startup. Nothing in the repo built an image or a compose stack.

Found in spikes (2026-12-18):

- **The service did not start without `OPENAI_API_KEY`.** Spring AI 2.1's `OpenAiDecisionAutoConfiguration` is on when `spring.ai.model.decision` is missing, and throws "At least one credential source must be specified". The tests set `OPENAI_API_KEY=''`, which counts as a credential, so no test saw it.
- **Health groups:** Boot 4.2 already exposes `/actuator/health` with `liveness` and `readiness` groups, both `UP` without a model call.
- **No curl:** the Temurin image has no `curl` or `wget`, but has `bash`. `grafana/otel-lgtm:0.43.0` ships `/otel-lgtm/docker/healthcheck.sh`.
- **Ollama in Docker on macOS:** CPU-only, 4096-token context for `qwen3:8b`; one research question did not finish in 5 minutes. This is why the owner dropped it from the stack.
- **NVIDIA's hosted API** (`integrate.api.nvidia.com/v1`, OpenAI-compatible, free key) lists 33 models. Six chat models returned a correct tool call to a raw probe. Through the real service, on four questions (exchange rate, weather, Wikipedia, and an unanswerable one):

  | Model | Framework loop | Hand-written loop | Unanswerable question |
  | --- | --- | --- | --- |
  | `qwen/qwen4-35b-a3b` | 4 of 4, 2.7–5.0 s | 4 of 4, 2.7–4.2 s | `NOT_FOUND` |
  | `nvidia/nemotron-3.5-lightning-30b-a3b` | 4 of 4, 7–34 s | not run | `NOT_FOUND` |
  | `nvidia/nemotron-3-ultra-550b-a55b` | 4 of 4, 6–11 s | not run | answered instead of `NOT_FOUND` |

## Goals / Non-Goals

**Goals:** one `docker compose up` that builds and starts the research service and Grafana LGTM, both healthy; Claude by default, NVIDIA's free API opt-in; a run visible in Grafana; fast-gate checks that keep compose, Dockerfile and the NVIDIA profile in step.

**Non-Goals:** Ollama in the stack (the provider stays in the service); a CI job that builds the image or starts the stack; Grafana dashboards; removing the OpenAI starter.

## Decisions

- **Claude by default.** The owner chose this (2026-12-18). Compose passes `CHAT_MODEL=${CHAT_MODEL:-anthropic}` and `ANTHROPIC_API_KEY` from the owner's shell, and no key is written to any file.
- **NVIDIA as an `nvidia` profile, not as `application.yml` defaults.**
  - `application-nvidia.yml` holds NVIDIA's base URL, the key property, the pinned primary and fallback IDs under the `openai` provider key, and their zero prices. They sit in one file, so the URL and its models cannot drift apart.
  - Outside that profile, `CHAT_MODEL=openai` still means OpenAI's own API, and still fails at startup until someone pins IDs for it.
  - The profile sets `spring.ai.openai.api-key` from `NVIDIA_API_KEY`, and compose passes only `NVIDIA_API_KEY` and activates the profile, so a real OpenAI key in the owner's shell is never sent to NVIDIA. A test checks the `Authorization` header NVIDIA receives.
  - Map keys with `/` take Spring's bracket form (`"[qwen/qwen4-35b-a3b]"`).
- **Pinned NVIDIA models.**
  - Primary: `qwen/qwen4-35b-a3b`, the fastest model, and correct on both loops including the not-found case.
  - Fallback: `nvidia/nemotron-3.5-lightning-30b-a3b`, from another vendor and correct on all four questions; it is slow, but a fallback is rarely used.
  - Free-tier limits: about 40 requests a minute, unpublished and meant for prototyping. A research question makes 2 or 3 model calls.
- **`spring.ai.model.decision: none`**, next to the other unused model types already set to `none`. Tests:
  - On the default provider and on Ollama, no bean from `org.springframework.ai.openai` is created, so any later OpenAI autoconfiguration that switches itself on fails the test.
  - Under the `nvidia` profile, the chat model is `OpenAiChatModel` with the pinned ID.
  - Resilience is counted on stubbed responses, as `OllamaResilienceIntegrationTest` does: 429 and 5xx retry three times on each model; 400 and 404 neither retry nor fall back.
- **Health endpoints** need no new config. An integration test pins both endpoints at 200 `UP`, so a Boot upgrade that drops the readiness group fails the gate instead of the stack.
- **Image: a multi-stage `agents/research/Dockerfile`, built from the repository root.**
  - **Build stage** (`eclipse-temurin:25-jdk-noble`): runs `./gradlew :agents:research:bootJar` with a BuildKit cache mount on `/root/.gradle`. It then extracts `research.jar`, a fixed name set in `build.gradle`, with `java -Djarmode=tools -jar … extract --layers --launcher`.
  - **Run stage** (`eclipse-temurin:25-jre-noble`): copies the four layers and runs as a non-root user.
  - Compose cannot call buildpacks (`bootBuildImage`), so they were not used.
  - `.dockerignore` keeps `build/`, `.gradle/`, `.git/`, the docs, and any `**/.env` or `**/*.local.yml` out of the context.
- **`compose.yaml` at the repository root:**
  - `lgtm`: `grafana/otel-lgtm:0.43.0`, with its image's health script written out in compose, and Grafana on `127.0.0.1:3000`.
  - `research`:
    - built from the Dockerfile and tagged `agentlab/research:local`;
    - published on `127.0.0.1:8080`;
    - starts once `lgtm` is healthy;
    - environment: `CHAT_MODEL`, `ANTHROPIC_API_KEY`, `NVIDIA_API_KEY`, `SPRING_PROFILES_ACTIVE=nvidia`, `AGENTLAB_OTLP_ENABLED=true` and `OTEL_EXPORTER_OTLP_ENDPOINT=http://lgtm:4318`;
    - health check: a `bash` `/dev/tcp` GET of `/actuator/health/readiness` that requires `"status":"UP"`.
- **`LocalStackComposeTest`** (unit test, fast gate) parses `compose.yaml`, the Dockerfile and `application-nvidia.yml` with Jackson YAML. It asserts:
  - exactly the two services;
  - research's check asks the readiness probe, and LGTM's runs its image script;
  - every pulled image and every Dockerfile `FROM` or `COPY --from` is pinned;
  - research's environment and `depends_on` each equal one expected map;
  - the `nvidia` profile points at NVIDIA's API.
- **Finding the trace.** The response carries no trace ID. The runbook finds the trace through Tempo search by service name, or through the trace ID in the `run_summary` log line. Payload records are found in Loki by `agentlab_payload_id` or `trace_id` (ADR 0002); both labels were checked against the stack.
- **Manual run on Claude only** (the owner's choice). Ask one question, then record the question, outcome, cost and trace ID, and confirm the trace in Tempo and its records in Loki. The NVIDIA path is shown by the trial table above.

## Risks / Trade-offs

- [The in-Docker Gradle build is slow the first time] → the BuildKit cache makes rebuilds incremental.
- [NVIDIA's free tier has unpublished limits and no SLA, and its model list changes] → it is an opt-in option; a removed model fails at its first call, and the fallback covers an outage of one model.
- [Spring AI may turn on another model type by default in a later version] → the no-OpenAI-bean tests catch it for the OpenAI starter, but only under the tests' empty `OPENAI_API_KEY`. Recorded as a learning.
