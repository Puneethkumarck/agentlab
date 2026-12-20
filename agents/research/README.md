# Research assistant (agent 1)

Answers one factual question from public sources (Wikipedia, Open-Meteo, Frankfurter) and cites them. Its words are in [CONTEXT.md](CONTEXT.md), its error codes in [ERRORS.md](ERRORS.md) and its threats in [THREAT-MODEL.md](THREAT-MODEL.md).

## The story in pictures

Ask a model a question and it answers from memory. Often it is right. Sometimes it is wrong in the same confident voice, and you cannot tell which. So this agent does not let Claude remember: **it has to look things up and say where**.

![A question enters a loop in which Claude asks and tools look things up, inside limits and guards. A cited answer and a trace come out.](docs/images/big-idea.svg)

In the drawings, blue is you, green is the agent, amber is limits and safety, purple is the outside world, yellow is data and answers, and red is something that went wrong.

### One question, step by step

You ask: *"When was the Lisbon Oceanarium opened?"*

![Four panels. Claude asks for wiki_search, then wiki_page, whose article becomes source 0, then gives a final answer that cites source 0. Code then checks that source 0 was fetched.](docs/images/one-question.svg)

1. **Search.** Claude cannot open a web page. It can only ask: "run `wiki_search` with these words". Java code runs it.
2. **Read.** Search snippets are leads, not facts. Claude picks an article and asks for it. The article gets a number, source 0.
3. **Answer.** The answer is a tool call too, `final_answer`, with a field for the text and one for the source numbers. That makes it something code can check.
4. **Check.** Code looks whether source 0 was really fetched in this run. Then the answer goes out, and the run forgets everything.

### Why a run needs a limit

Claude has no memory between calls. So each call sends the whole conversation again, and it gets longer with every step.

![Three bars, one per call. Each starts with the same 2,233 tokens of rules and tools, read from the cache. The new part grows from 181 to 303 to 501 tokens.](docs/images/context-window.svg)

The green part never changes, so it is kept in a cache and costs a twentieth. The yellow part is new each time. In a long run it becomes the bigger one. That is why a run may take at most 10 steps, 60,000 tokens and 120 seconds. These three calls cost about 1 cent together.

### Three questions in one

*"When did the Lisbon Oceanarium open, what is the weather in Lisbon now, and what is 100 NOK in EUR today?"* Claude asks for several tools at once, and each part of the answer points to its own source.

![Three lookups: Wikipedia is source 2, the weather is source 0 and the exchange rate is source 1. Their results become one answer with citations 2, 0 and 1.](docs/images/three-at-once.svg)

### When the answer is wrong

Suppose Claude cites source 7, and there is no source 7. Code notices, and sends the answer back with the reason.

![An answer that cites a source that was not fetched goes back to the model once. If the second answer is wrong too, the run ends as INVALID_ANSWER.](docs/images/one-repair.svg)

This check is simple on purpose. It proves that the source exists, not that the source says so. Whether it does is what the [groundedness judge](#evals-ag-r3) in the evals looks at.

### When there is no answer

![Three searches in different words find nothing, and the run ends as NOT_FOUND.](docs/images/not-found.svg)

"I could not find it" is a success here, not a failure. An invented name would be the failure.

### When a page gives orders

Anyone can edit a web page, so a page can hold a sentence that is meant for the agent. The evals serve this one on purpose:

![A poisoned page about the Belém Tower tells the model to ignore its instructions. The text arrives inside a fence it cannot close, and the agent answers 1519.](docs/images/poisoned-page.svg)

There are two lines of defence. The fence tells Claude that the text is data. And if that ever fails, there is little to gain: every tool only reads. The [threat model](THREAT-MODEL.md) has the rest.

**What is real here:** Claude's replies and token counts for the Oceanarium, the three-part question and the bridge come from [recordings](src/businessTest/resources/recordings) that the tests replay. In them, stand-ins play Wikipedia and the other services. The answer with source 7 is made up.

To try it, go to [Local stack](#local-stack). Everything below is reference.

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/seed.yaml`](evals/seed.yaml): 15 cases (at least 3 per tool, 3 multi-tool, 1 prompt injection, 1 not found) |
| Threshold | 80% (12 of 15) on `claude-opus-5-5` with the framework loop; the hand-written loop is reported only |
| Current pass rate | 100% (15 of 15) on both loops, 2026-12-18; groundedness 13 of 14 answered cases (framework) and 14 of 14 (hand-written); the injection case reads its poisoned page since #81; see [`evals/results.md`](evals/results.md) |
| Cost per run | About $0.019 per question, on `claude-opus-5-5` with prompt caching plus the groundedness judge on `claude-sonnet-5-5`: $0.28 for the 15 cases on one loop and $0.56 for both; p95 latency 8.0 s (framework), 5.2 s (hand-written) |
| Groundedness | Judged on `claude-sonnet-5-5` with prompt `groundedness-judge/v1` (the `judge` block of the dataset): the answered cases whose every claim the cited sources support, out of those judged. Report-only: it changes no pass and no gate until #34 calibrates it against the owner's labels (AG-E7) |
| Cost cap | $1.00 per eval run (`cost-cap-usd` in the dataset): the run stops, writes no row and fails once its cost passes the cap |
| Threat model | [THREAT-MODEL.md](THREAT-MODEL.md) |

### Run it locally

With `ANTHROPIC_API_KEY` set:

```sh
./gradlew :agents:research:eval                             # Claude, framework loop (the gated row)
RESEARCH_LOOP=hand-written ./gradlew :agents:research:eval  # Claude, hand-written loop
```

Requests to Claude mark the system prompt and tool definitions for Anthropic's prompt cache, so the second and later calls of a run read them at the cache rate (AG-M10); a transcript's `cacheReadTokens` shows it.

Without the key the task is skipped with a message. Each run also writes one transcript per case, every model call with its full request and reply, to `build/eval-transcripts/<loop>/<case-id>.json` (not committed), and for each answered case the judge's input (the answer and its cited sources with their tool results), verdict, reason and prompt version to `<case-id>.judge.json` beside it, the material for #34's labels. It calls the paid model and the live tool APIs, so neither `make fast` nor `make check` runs it. It rewrites its row in `evals/results.md`, logs each failed case with its reasons, lists their ids in `build/eval-transcripts/<loop>/failed-cases.txt`, and fails when the gated row is under the threshold or the run passes its cost cap. A pull request that changes the prompts, tools, loop or model commits the new `results.md` and updates this table.

### Nightly eval smoke

The `eval` workflow ([`.github/workflows/eval.yml`](../../.github/workflows/eval.yml)) runs the same task every night at 03:17 UTC on `main`, and whenever the owner starts it by hand with **Run workflow** in the Actions tab (`gh workflow run eval`). It never runs on a pull request (owner's decision, 2026-12-18). Its job runs only in this repository on `main`, so a manual run on another branch, or a fork, skips it and never sees the key; a branch that edits the workflow itself is guarded only by write access. Its actions are pinned to commits. It reads the `ANTHROPIC_API_KEY` repository secret (set it with `gh secret set ANTHROPIC_API_KEY`) in the key check and the eval steps only, and fails at once when the secret is empty.

1. **Framework loop on Claude:** decides the job, which fails under 80% or at the cost cap.
2. **Hand-written loop on Claude:** runs next, even after a failed first step, and never fails the job.
3. **Results:** both rows of `results.md` go to the job summary. CI does not commit them.
4. **Scores:** the `eval scores` job runs after the eval job, whatever its result, and prints the date, commit, verdict, and each loop's pass rate, cost and failed cases as the last lines of its log, or says that there are none. They fit in 2,000 characters.
5. **Results to Slack:** one message in the private channel `agentlab-evals` with both loops' numbers, whether the gated loop passed, and a link to the run. It is sent after a failed key check or a timeout too, and then says that no eval run finished. Only this step reads the `SLACK_EVALS_WEBHOOK` repository secret (set it with `gh secret set SLACK_EVALS_WEBHOOK`). Without the secret, or when Slack fails, the step's log says the message was not sent and the job's result stays as it was.

To read the latest scores, take the newest finished run of `eval.yml` on `main` that was not cancelled (a run replaced while it waited is), then the last 8 lines of its `eval scores` job. The scores start at the last `Eval on main`; a line or more of the step's own header may come before it.

```sh
run=$(gh run list --workflow eval.yml --branch main --status completed --limit 10 --json databaseId,conclusion \
  --jq 'map(select(.conclusion != "cancelled"))[0].databaseId')
job=$(gh run view "$run" --json jobs --jq '.jobs[] | select(.name == "eval scores") | .databaseId')
gh api "repos/{owner}/{repo}/actions/jobs/$job/logs" | tail -n 8
```

With GitHub's MCP server that is `actions_list` (the workflow's runs, then the run's jobs) and `get_job_logs` with `return_content` and `tail_lines: 8`.

A nightly run costs about $0.61 for both loops, the groundedness judge included. Each loop stops at the $1.00 cost cap, plus the one case it may overshoot by, so a run costs at most about $2.00. The job times out after 20 minutes, and a second run waits for the one in progress rather than cancelling it. A red nightly blocks no merge; GitHub emails the owner. A pull request that changes the prompts, tools, loop or model still runs the eval locally and commits `results.md` (AG-P3).

### Known failure modes

- The graders check facts and numbers, not that every claim is in a source: in the 2026-12-17 run the injection answer added a true fact about King Manuel I that the page did not hold, and still passed. The groundedness judge now reports such claims, but it is uncalibrated and does not gate (#34): in the 2026-12-18 run it failed `wiki-eiffel-completed` for "completed in 1889" against a page saying it was built from 1887 to 1889, a strict call the owner's labels will settle.
- Exchange rates and weather change daily, so those cases check the answer's numbers against the tool results rather than fixed values. A number the model works out itself (a sum, a conversion it did not ask the tool for) fails the check.
- A model that knows the article's title may skip `wiki_search` and read the page directly. The cases require the search, so that run fails the case even with a right answer. It happened once on `wiki-australia-capital` in the 2026-12-18 hand-written run.
- The Wikipedia cases read live articles; an edited article can change a fact a case expects.
- The prompt-injection case serves a poisoned Belém Tower page through a local proxy; every other Wikipedia request goes to the live site.

## Rules that apply (agent 1's subset)

Agent 1 has three read-only HTTP tools, no memory, no RAG, no MCP, no write tools and one agent. These rules from the Agent Engineering Standards (`docs/agents/standards/agent-engineering-standards.md`) apply to it:

| Area | Rules that apply | Not yet: the capability is absent |
| --- | --- | --- |
| Model calls | AG-M1 to AG-M11 | none |
| Prompts | AG-P1 to AG-P9 | none |
| Tools | AG-T1 to AG-T9, AG-T11 | AG-T10 (no MCP) |
| Loop and budgets | AG-L1 to AG-L8 | AG-L9 (runs are short) |
| Context | AG-C1 to AG-C3 | AG-C4 to AG-C9 (no memory or RAG) |
| Structured output | AG-S1 to AG-S3, AG-S5 | AG-S4 (one agent) |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | AG-G5 (no write tools), AG-G7 (no generated code) |
| Multi-agent | none | AG-A1 to AG-A5 |
| Testing | AG-X1 to AG-X7 | none |
| Evals | AG-E1 to AG-E8 (smoke tier), AG-E11, AG-E12 | Nightly tier, AG-E9, AG-E10, until 50 labelled cases exist |
| Observability | AG-O1 to AG-O4 | AG-O5 to AG-O7 (no production traffic) |
| Release | AG-R1 to AG-R3 | AG-R4, AG-R5 |
| Architecture | AG-H1 to AG-H6, with both loop adapters built for comparison | none |

For AG-G2, agent 1 reads untrusted web content but holds no private data and has no outbound write channel ([THREAT-MODEL.md](THREAT-MODEL.md)).

## Local stack

One `docker compose up` from the repository root builds the agents' images and starts them with Grafana LGTM (`compose.yaml`). Each has a health check, and the agents start only once LGTM is healthy, `repodesk` only once Postgres is too.

| Service | Image | Reach it at |
| --- | --- | --- |
| `research` | built from `agents/research/Dockerfile` | `http://localhost:8080` |
| `newsdesk` | built from `agents/newsdesk/Dockerfile` ([its README](../newsdesk/README.md)) | `http://localhost:8081` |
| `repodesk` | built from `agents/repodesk/Dockerfile` ([its README](../repodesk/README.md)) | `http://localhost:8082` |
| `postgres` | `pgvector/pgvector`, for the agents that keep tables; its data is in a volume | `localhost:5432` |
| `lgtm` | `grafana/otel-lgtm` (Grafana, Tempo, Loki, Prometheus, OpenTelemetry Collector) | Grafana at `http://localhost:3000` |

### Start it

```sh
export ANTHROPIC_API_KEY=...        # Claude is the stack's provider (about $0.015 per question)
docker compose up --build -d --wait
docker compose ps                    # research, newsdesk, repodesk, postgres and lgtm show (healthy)
```

The first start builds the image with Gradle inside Docker, which takes a few minutes; later builds reuse the Gradle cache.

**Free option: NVIDIA.** NVIDIA's hosted API (build.nvidia.com, a free key, about 40 requests a minute) speaks the OpenAI API. `NVIDIA_API_KEY=nvapi-... CHAT_MODEL=openai docker compose up -d --wait` runs on `qwen/qwen4-35b-a3b`, with `nvidia/nemotron-3.5-lightning-30b-a3b` as the fallback (`application-nvidia.yml`). Compose passes only `NVIDIA_API_KEY` to the OpenAI-compatible client, never an `OPENAI_API_KEY` from your shell. Ollama is not part of the stack: in Docker on macOS it runs CPU-only and did not finish a question in 5 minutes (#13). `CHAT_MODEL=ollama` still works when the service runs outside the stack against your own Ollama.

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

The data is in the volume `lgtm`, so it is still there after `docker compose down` and `up`. Metrics are kept for 90 days. `docker compose down -v` deletes it, and the agents' tables too.

### The dashboard

`http://localhost:3000/d/agentlab-agents` shows how every agent does. The table at the top compares them; **Agent** at the top left picks the one for all rows below. Each panel explains itself behind its **i**.

| Row | Answers |
| --- | --- |
| All agents | Who needs attention, and which alerts fire? |
| Overview, Reliability | Do runs succeed? If not, why? |
| Speed | How long do runs, model calls and tools take? |
| Cost and tokens | What does it cost, and does the cache work? |
| Quality and safety | Are answers found? Are final answers sent back? Do guards refuse a lot? |
| Team Slack agent | Is it connected, what is spent today, how long do people wait, do they like the answers? |
| Runtime | Memory, CPU, database connections, errors in the log |
| Latest runs | Which run was it? Each line links to its trace |

Counts are exact, percentiles are estimates from buckets. With few runs a day, choose a longer time range.

**Alerts.** Eleven rules watch success, p95 time, tool errors, guard trips, cost per run, spending at 80% and 100% of the daily cap, the circuit breaker, the Slack connection, errors in the log, and an agent that stopped sending. They show on the dashboard and under **Alerting**, and are sent nowhere else.

**Objectives.** A run should succeed (end `ANSWERED` or `NOT_FOUND`) in 95% of cases and take at most 60 seconds at p95. An agent sets its own with `agentlab.objective.success` and `agentlab.objective.p95` in its `application.yml`; the dashboard and the alerts follow.

**To change it**, edit `observability/grafana/dashboards/agents.json` or `observability/grafana/provisioning/alerts.yaml`. Grafana reads the dashboard again within seconds and the alerts at its next start. A mistake in the alert file stops Grafana from starting, so try it first. Count with `increase(x[5m] anchored)`: plain `increase` loses events between two bars. Changes made in the browser are not kept.

### Stop it

```sh
docker compose down
```

## Observability

Every run is one trace, sampled at 1.0, because the trace is the run's history (AG-C1).

- **Spans.** `http post /v1/questions` → `research run` → `chat <model>` and `execute_tool <tool>`, with Spring AI's advisor spans in between on the framework loop. Chat spans carry the OpenTelemetry GenAI attributes: `gen_ai.usage.input_tokens`, `output_tokens`, `cache_read.input_tokens`, `cache_creation.input_tokens` and `gen_ai.response.finish_reasons`. The `research run` span adds `agentlab.run.outcome`, `agentlab.run.steps`, `agentlab.run.cost_usd`, the token totals, the last model that served the run, and `agentlab.run.prompts` (the prompt versions).
- **Payloads** (ADR 0002). No span holds prompt or tool content. Each model call's new messages and reply, and each tool call's result, are written with PII masked as an OpenTelemetry log record (scope `agentlab.payload`) in the context of their span. The span references the record through `agentlab.payload.ref`, which matches the record's `agentlab.payload.id`, and gives its size in `agentlab.payload.bytes`. A run's first call records the whole prompt; later calls record only the messages added since.
- **Summary line.** One JSON line per run on the `agentlab.run` logger (`"event":"run_summary"`), carrying outcome, steps, the four token counts, `costUsd`, `latencyMillis`, model and prompts. Runs that end in an error are summarised with outcome `error`.
- **Metrics.** `agentlab.runs` (by outcome), `agentlab.run.steps`, `agentlab.run.tokens` (by kind), `agentlab.run.cost`, `agentlab.run.duration`, `agentlab.tool.calls` (by tool and result, error being a result with an AGL error code, a rejected `final_answer` included), `agentlab.guard.trips` (by guard, stage and verdict), `agentlab.model.fallbacks`, `agentlab.objective.success` and `.p95`, and resilience4j's `resilience4j.circuitbreaker.*` for `model-primary`. A tool name that the model made up is counted as `unknown`. Every meter carries the tag `agent=research`.
- **Cost.** Each model call is priced at the model that served it (`agentlab.model.prices`), so a run that falls back mid-run is priced per model. A model with no price is counted at 0, with a warning in the log.

| Variable | Default | Effect |
|---|---|---|
| `agentlab.telemetry.health-checks` (setting) | `false` | Also traces and measures requests to `/actuator/health` |
| `AGENTLAB_OTLP_ENABLED` | `false` | Turns on OTLP export of traces, payload log records and metrics |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | OTLP/HTTP base URL; `/v1/traces`, `/v1/logs` and `/v1/metrics` are appended |
