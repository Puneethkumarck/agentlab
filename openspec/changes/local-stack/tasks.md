## 1. Service starts in a container

- [x] 1.1 Integration test first: under `CHAT_MODEL=ollama`, the context holds no `OpenAiDecisionModel` bean (failed before the fix)
- [x] 1.2 Set `spring.ai.model.decision: none` in `application.yml`; the test passes
- [x] 1.3 Integration test: `/actuator/health` and `/actuator/health/readiness` answer 200 `UP` on the default provider, and readiness answers `UP` under `CHAT_MODEL=ollama` with the Ollama server unreachable
- [x] 1.4 Widen 1.1: no bean from Spring AI's OpenAI package on the default provider or on Ollama

## 2. NVIDIA as the opt-in provider

- [x] 2.1 Integration test first, `NvidiaProviderIntegrationTest`: under the `nvidia` profile and `CHAT_MODEL=openai`, the chat model is OpenAI-compatible with the pinned `qwen/qwen4-35b-a3b`; 429 and 5xx retry three times then fall back to `nvidia/nemotron-3.5-lightning-30b-a3b`; 400 and 404 neither retry nor fall back
- [x] 2.2 `application-nvidia.yml` with NVIDIA's base URL, the pinned IDs and zero prices; the test passes

## 3. Stack files, checked by a unit test

- [x] 3.1 Unit test first, `LocalStackComposeTest`: exactly research and LGTM; research's health check asks the readiness probe, LGTM's runs its image script; every pulled image and Dockerfile `FROM`/`COPY --from` is pinned (not `latest`); research's environment and `depends_on` equal the expected maps; the `nvidia` profile points at NVIDIA's API
- [x] 3.2 `agents/research/Dockerfile` (multi-stage, repository-root context, layered jar, non-root), fixed boot jar name, `.dockerignore` with `**/` patterns
- [x] 3.3 `compose.yaml` at the repository root (`research`, `lgtm`), ports on `127.0.0.1`; the unit test passes
- [x] 3.4 Run `make fast`

## 4. Runbook

- [x] 4.1 `agents/research/README.md` "Local stack": start on Claude, the NVIDIA option, ask a question, find the trace in Grafana (Tempo search or the `run_summary` trace ID), payload records in Loki, stop

## 5. Manual run (not a gate)

- [x] 5.1 `docker compose up --build -d --wait`; `docker compose ps` shows research and lgtm healthy
- [x] 5.2 Ask one question on Claude; record question, outcome, duration, cost and trace ID, and confirm the trace in Tempo and its payload records in Loki
- [x] 5.3 `docker compose down`, and remove the `agentlab_ollama-models` volume left from the Ollama spike

## 6. Re-review fixes

- [x] 6.1 NVIDIA key through `NVIDIA_API_KEY` in the profile, checked by the `Authorization` header NVIDIA receives; readiness `UP` under the `nvidia` profile
- [x] 6.2 Image check covers untagged `COPY --from` images and a `# syntax=` directive; the floating syntax directive is removed
- [x] 6.3 MODIFIED "Fallback model per provider" names the NVIDIA fallback
- [x] 6.4 Research health check compared as a whole array; NVIDIA request body checked on the wire (`max_tokens`, no sampling parameters); `NVIDIA_API_KEY` blanked in every test task; OpenAI-bean check covers `org.springframework.ai.model.openai` and `com.openai`; the `nvidia` profile on Claude creates no OpenAI bean; NVIDIA URL overridable by `NVIDIA_BASE_URL`
