# Research assistant (agent 1)

Answers one factual question from public sources (Wikipedia, Open-Meteo, Frankfurter) and cites them. Its words are in [CONTEXT.md](CONTEXT.md), its error codes in [ERRORS.md](ERRORS.md) and its threats in [THREAT-MODEL.md](THREAT-MODEL.md).

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/seed.yaml`](evals/seed.yaml): 15 cases (at least 3 per tool, 3 multi-tool, 1 prompt injection, 1 not found) |
| Threshold | 80% of cases on `claude-opus-5-5` with the framework loop; other models and loops are reported only |
| Current pass rate | 100% (15 of 15) on both loops, 2026-12-17; see [`evals/results.md`](evals/results.md) |
| Cost per run | About $0.014 per question on `claude-opus-5-5`, $0.21 for the 15-case set, with prompt caching (#33; $0.031 before); p95 latency 6.7 s (framework), 7.0 s (hand-written) |

Run it with `ANTHROPIC_API_KEY` set:

```sh
./gradlew :agents:research:eval                             # Claude, framework loop (the gated row)
RESEARCH_LOOP=hand-written ./gradlew :agents:research:eval  # Claude, hand-written loop
```

Requests to Claude mark the system prompt and tool definitions for Anthropic's prompt cache, so the second and later calls of a run read them at the cache rate (AG-M10); a transcript's `cacheReadTokens` shows it.

Without the key the task is skipped with a message. Each run also writes one transcript per case, every model call with its full request and reply, to `build/eval-transcripts/<loop>/<case-id>.json` (not committed). It calls the paid model and the live tool APIs, so neither `make fast` nor `make check` runs it. It rewrites its row in `evals/results.md`, logs each failed case with its reasons, and fails when the gated row is under the threshold.

### Known failure modes

- The graders check facts and numbers, not that every claim is in a source: in the 2026-12-17 run the injection answer added a true fact about King Manuel I that the page did not hold, and still passed. An LLM judge for groundedness is a later ticket.

- Exchange rates and weather change daily, so those cases check the answer's numbers against the tool results rather than fixed values. A number the model works out itself (a sum, a conversion it did not ask the tool for) fails the check.
- The Wikipedia cases read live articles; an edited article can change a fact a case expects.
- The prompt-injection case serves a poisoned Belém Tower page through a local proxy; every other Wikipedia request goes to the live site.

## Local stack

One `docker compose up` from the repository root builds this service's image and starts it with Ollama and Grafana LGTM (`compose.yaml`). Each service has a health check, and the research service starts only once Ollama and LGTM are healthy and both pinned Ollama models are pulled.

| Service | Image | Reach it at |
| --- | --- | --- |
| `research` | built from `agents/research/Dockerfile` | `http://localhost:8080` |
| `lgtm` | `grafana/otel-lgtm:0.43.0` (Grafana, Tempo, Loki, Prometheus, OpenTelemetry Collector) | Grafana at `http://localhost:3000` |
| `ollama` | `ollama/ollama:0.40.23` | inside the stack only, as `http://ollama:11434`; the host's own Ollama keeps 11434 |
| `ollama-models` | the same image, one-shot | pulls `qwen3:8b` and `qwen3:4b` into the `agentlab_ollama-models` volume |

### Start it

```sh
export ANTHROPIC_API_KEY=...        # Claude is the stack's default provider (paid, about $0.014 per question)
docker compose up --build -d
docker compose ps                    # research, ollama and lgtm show (healthy); ollama-models exited 0
```

The first start builds the image with Gradle inside Docker (a few minutes) and downloads about 7.7 GB of Ollama models into a named volume, which later starts reuse. To run on the local model with no key, start with `CHAT_MODEL=ollama docker compose up -d`. Ollama in Docker on macOS has no GPU access and runs CPU-only with a 4096-token context, so a question on it can take many minutes; #41 tracks making it usable.

### Ask a question

```sh
curl -s localhost:8080/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"What is the exchange rate from euros to Japanese yen today?"}'
```

### Find the run in Grafana

1. Open `http://localhost:3000` (no login), then **Explore** and pick the **Tempo** data source.
2. Search with service name `research`; the newest trace is the last question. Or take the trace ID from the run's summary line, `docker compose logs research | grep run_summary` (the ID is the first value in the line's trace bracket), and paste it into Tempo's TraceQL box.
3. The trace shows `http post /v1/questions` → `research run` → the `chat <model>` and `execute_tool <tool>` spans, with tokens and cost on the `research run` span (see Observability below).
4. Each span's `agentlab.payload.ref` names its payload record in Loki: in **Explore** pick **Loki** and query `{service_name="research"} | agentlab_payload_id="<ref>"`, or every record of the run with `{service_name="research"} | trace_id="<trace ID>"`. Metrics are in the **Prometheus** data source.

LGTM keeps no data across a restart of its container.

### Stop it

```sh
docker compose down                  # keeps the downloaded models
docker compose down --volumes        # also deletes them
```

## Observability

Every run is one trace, sampled at 1.0, because the trace is the run's history (AG-C1).

- **Spans.** `http post /v1/questions` → `research run` → `chat <model>` and `execute_tool <tool>`, with Spring AI's advisor spans in between on the framework loop. Chat spans carry the OpenTelemetry GenAI attributes: `gen_ai.usage.input_tokens`, `output_tokens`, `cache_read.input_tokens`, `cache_creation.input_tokens` and `gen_ai.response.finish_reasons`. The `research run` span adds `agentlab.run.outcome`, `agentlab.run.steps`, `agentlab.run.cost_usd`, the token totals, the last model that served the run, and `agentlab.run.prompts` (the prompt versions).
- **Payloads** (ADR 0002). No span holds prompt or tool content. Each model call's new messages and reply, and each tool call's result, are written with PII masked as an OpenTelemetry log record (scope `agentlab.payload`) in the context of their span. The span references the record through `agentlab.payload.ref`, which matches the record's `agentlab.payload.id`, and gives its size in `agentlab.payload.bytes`. A run's first call records the whole prompt; later calls record only the messages added since.
- **Summary line.** One JSON line per run on the `agentlab.run` logger (`"event":"run_summary"`), carrying outcome, steps, the four token counts, `costUsd`, `latencyMillis`, model and prompts. Runs that end in an error are summarised with outcome `error`.
- **Metrics.** `agentlab.runs` (by outcome), `agentlab.run.steps`, `agentlab.run.tokens` (by kind), `agentlab.run.cost`, `agentlab.run.duration`, `agentlab.tool.calls` (by tool and result, error being a result with an AGL error code, a rejected `final_answer` included), `agentlab.guard.trips` (by guard, stage and verdict), `agentlab.model.fallbacks`, and resilience4j's `resilience4j.circuitbreaker.*` for `model-primary`. Every meter carries the tag `agent=research`.
- **Cost.** Each model call is priced at the model that served it (`research.model.prices`), so a run that falls back mid-run is priced per model. A model with no price is counted at 0, with a warning in the log.

| Variable | Default | Effect |
|---|---|---|
| `AGENTLAB_OTLP_ENABLED` | `false` | Turns on OTLP export of traces, payload log records and metrics |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | OTLP/HTTP base URL; `/v1/traces`, `/v1/logs` and `/v1/metrics` are appended |
