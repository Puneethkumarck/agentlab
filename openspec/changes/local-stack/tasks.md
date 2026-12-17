## 1. Service starts in a container

- [x] 1.1 Integration test first: under `CHAT_MODEL=ollama`, the context holds no `OpenAiDecisionModel` bean (fails today)
- [x] 1.2 Set `spring.ai.model.decision: none` in `application.yml`; the test passes
- [x] 1.3 Integration test: `/actuator/health` and `/actuator/health/readiness` answer 200 `UP` on the default provider, and readiness answers `UP` under `CHAT_MODEL=ollama` with the Ollama server unreachable

## 2. Stack files, checked by a unit test

- [x] 2.1 Unit test first, `LocalStackComposeTest`: the three long-running services declare health checks; every compose `image:` and Dockerfile `FROM` is pinned (not `latest`); `ollama-models` pulls exactly `research.model.ids.ollama` and `research.model.fallback-ids.ollama`; research's default `CHAT_MODEL` is `anthropic` and OTLP points at `lgtm`
- [x] 2.2 `agents/research/Dockerfile` (multi-stage, repository-root context, layered jar, non-root) and `.dockerignore`
- [x] 2.3 `compose.yaml` at the repository root (`lgtm`, `ollama`, `ollama-models`, `research`), with ports on `127.0.0.1`; the unit test passes
- [x] 2.4 Run `make fast`

## 3. Runbook

- [x] 3.1 `agents/research/README.md`: a "Local stack" runbook: start (Anthropic default, `CHAT_MODEL=ollama` for free), ask a question, find the trace in Grafana (Tempo search or the `run_summary` trace ID), payload records in Loki, stop and clean up, first-run model download and CPU-only Ollama notes

## 4. Manual run (not a gate)

- [ ] 4.1 `docker compose up --build` from the repository root; `docker compose ps` shows all three services healthy
- [ ] 4.2 Ask one question on the default provider (Claude); record question, outcome, duration and trace ID, and save a screenshot of the Grafana trace for the pull request; with `CHAT_MODEL=ollama` check only that research starts healthy
- [ ] 4.3 Open a follow-up `ready-for-agent` issue for Ollama run time in the stack (CPU-only, 4096-token context; spike did not finish a question in 5 minutes)
- [ ] 4.4 `docker compose down`
