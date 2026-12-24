# AgentLab

AgentLab is a collection of AI agents that do real work, and the shared platform that keeps them within limits. An agent is a program that lets an AI model decide its next step: look something up, read it, look again, then answer. That makes it useful, and also risky: left alone it can spend too much, never stop, or obey a stranger's text.

> **In one line:** one platform that keeps AI agents on a leash, and shows you everything they do.

![Three panels. An agent is a loop: ask, read, ask again. Left alone it can spend, never stop, or obey a stranger. AgentLab builds the leash once for all agents: guards, limits and a trace.](docs/images/why-a-platform.svg)

It is a learning project, built the way you would build for production. It is for developers who want to see how such agents are made, tested and watched, in Java and Spring AI.

**What you can do with it today**

| You want to | Use |
| --- | --- |
| Get a fact, the weather or an exchange rate, with its source | [Research assistant](agents/research/README.md) |
| Read a day of stablecoin news as a short digest, on request or daily in a Slack channel | [Stablecoin news desk](agents/newsdesk/README.md) |
| Let your team ask questions about its GitHub repository in Slack | [Team Slack agent](agents/repodesk/README.md) |
| Ask what the stablecoin law of the EU, the US or Japan says, with the exact provision, on a web page or over HTTP | [Regulation assistant](agents/regulation/README.md) |
| See what an agent did, how long it took and what it cost | [The dashboard](#see-what-happens) |

**What every agent has in common:** hard limits on steps, tokens and time, sources for its answers, distrust of the text it reads, a trace of every run, and evals that measure how good it is.

> **Before you start it:** the agents call a paid model, at about $0.02 to $0.07 per answer. They have no login, so keep their ports on your own machine ([Security](#security)). They can be wrong, so check the sources when it matters.

To try it, go to the [quick start](#quick-start). You need Docker and an Anthropic API key.

**Stack:** Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Claude · Postgres with pgvector · OpenTelemetry and Grafana · Gradle. Exact versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

| Understand it | Use it | Work on it |
| --- | --- | --- |
| [The agents](#the-agents) | [Quick start](#quick-start) | [Development](#development) |
| [What the platform does](#what-the-platform-does) | [Configuration](#configuration) | [Evals](#evals) |
| [See what happens](#see-what-happens) | [Observability settings](#observability) | [CI and dependency updates](#ci-and-dependency-updates) |
| [Inside an agent](#inside-an-agent) | [Security](#security) | [Repository layout](#repository-layout) |
| [How we know it works](#how-we-know-it-works) | [License](#license) | [Documentation](#documentation) · [Contributing](#contributing) |

The colours mean the same in every drawing: blue is people, green is the agent, amber is limits and safety, purple is the outside world, yellow is data and answers, and red is something that went wrong.

## The agents

Four are built and one partly. Who decides what happens next? **Each has its own picture story**, linked in the table.

![The research assistant loops over its tools until it can answer. The news desk turns a day of news into a checked digest, on request or daily in Slack. The Slack agent decides whether a message is for it, reads GitHub and replies in the thread. The study coach teaches a concept, and asks about it again days and weeks later. The regulation assistant searches the law, follows a reference from one article to the next, and cites both.](docs/images/agent-shapes.svg)

| # | Agent | What it does | Interface | State | In pictures |
| --- | --- | --- | --- | --- | --- |
| 1 | [Research assistant](agents/research/README.md) | Answers one factual question from Wikipedia, Open-Meteo and Frankfurter, with citations | `POST /v1/questions` | Built, with two interchangeable agent loops | [Its story](agents/research/README.md#the-story-in-pictures) |
| 2 | [Stablecoin news desk](agents/newsdesk/README.md) | Turns one captured day of news feeds into a digest of stories about stablecoins and AI agents that handle money, and sends it to a Slack channel if you want | `POST /v1/digests`, Slack (`/digest` and a daily message) | All six variants built (`chain`, the default, `route`, `parallel`, `orchestrator-workers`, `evaluator-optimizer` and `baseline`) | [Its story](agents/newsdesk/README.md#the-story-in-pictures) |
| 3 | [Team Slack agent](agents/repodesk/README.md) | Answers a team's questions in Slack threads from its GitHub repository, with links to the sources | Slack (Socket Mode) | Built; see its [go-live checklist](agents/repodesk/docs/go-live.md) before use | [Its story](agents/repodesk/README.md#the-story-in-pictures) |
| 4 | [Regulation assistant](agents/regulation/README.md) | Answers questions about stablecoin law and cites the exact provisions | [Web page](agents/regulation/README.md#open-the-page), `POST /v1/questions` | Built, with four variants compared, one of them on LangGraph4j; it holds MiCA, the E-Money Directive, the US GENIUS Act and Japan's Payment Services Act | [Its story](agents/regulation/README.md#the-story-in-pictures) |
| 5 | [Study coach](agents/coach/README.md) | Teaches a course on building AI agents over many sessions, and remembers the learner | `POST /v1/learners/{learner}/sessions` | Built; it passed all 21 of its eval scenarios | [Its story](agents/coach/README.md#the-story-in-pictures) |

Eight more are planned, each with something new to learn.

![A road with thirteen stops. 1 research assistant, 3 team Slack agent, 4 regulation RAG and 5 study coach are built, 2 stablecoin news desk is partly built. Planned: 6 deep research, 7 data analyst, 8 crypto MCP server, 9 investment committee, 10 KYC onboarding, 11 multimodal support, 12 issue-to-PR coder, 13 platform capstone.](docs/images/road.svg)

## What the platform does

![HTTP requests reach four of the five agents. The news desk and the team Slack agent are in Slack. All five stand on platform-core, which provides run limits, guards, fallback, answer checks, prompts, cost and traces, and talks to Claude and Grafana. The agents read Wikipedia, weather, exchange rates, news, laws, a course and GitHub, and keep data in Postgres.](docs/images/whole-picture.svg)

### Every call passes the same gates

![Each model call passes four gates on its way to Claude: guard, budget, cost and fallback. The reply comes back through them. A refused request ends the run before Claude is called.](docs/images/safety-rails.svg)

### Every run ends in one named way

![One run leads to three groups of outcomes. It did its job: ANSWERED, NOT_FOUND. It hit a limit: STEP_LIMIT, BUDGET_EXHAUSTED, TIMEOUT, STAGNATED. It was stopped: GUARD_TRIPPED, INVALID_ANSWER, MODEL_REFUSED.](docs/images/outcomes.svg)

The words used here (run, step, outcome, guard trip) are defined in the [platform's glossary](platform-core/CONTEXT.md). **One level deeper:** [the platform's architecture](docs/architecture/README.md) shows its modules, one run step by step, and what an agent plugs in.

### What every agent gets

| `platform-core` gives every agent | What it does |
| --- | --- |
| Bounded runs | A limit on steps, tokens and time. Two identical steps in a row stop a tool loop |
| Model resilience | Retries with backoff, a circuit breaker and a pinned fallback model |
| Validated answers | Replies are typed and checked by code, with at most one repair |
| Guardrails | Input and output guards that fail closed, fences around untrusted text, and masking of personal data and secrets |
| Versioned prompts | Prompts are files with a version, and each run records the versions it used |
| Cost and telemetry | Tokens and US dollars per run, as traces, metrics and one summary log line |

## See what happens

![One run leaves a trace, metrics, a summary line and payload records with personal data masked. Each answers its own question, from where the time went to what Claude read.](docs/images/one-trace.svg)

### Start with the dashboard

The team Slack agent during four real hours of development, 2026-12-20:

![Grafana dashboard of the team Slack agent: 29 runs, 89.7% succeeded, p95 49 seconds, $3.50 in total, $0.121 per run, and one firing alert named Too few runs succeed.](docs/images/dashboard.png)

**89.7% is under the objective of 95%, so the alert fires.** Why? One step limit, one used-up budget, one guard trip.

### Follow one red number

![Grafana table of the latest runs with start time, cost, outcome, steps, model and duration.](docs/images/latest-runs.png)

**Row 1:** a guard said no. 35.7 ms, 0 steps, $0. **Row 3:** an ordinary answer. 3 steps, 8.93 s, 2.5 cents. Click it:

<img src="docs/images/trace.png" width="760" alt="Grafana trace of one run of 8.93 seconds. The spans guard, run-budget, run-cost and model-fallback are nested around the call to claude-opus-5-5, followed by the tool call github_list_issues.">

**The three blocks at the top are the loop:** three calls to Claude, with a short tool call in between.

### Watch the money

![Grafana: $6.30 saved by caching, 80% of input read from the cache, and charts of cost per hour, cost per run, tokens by kind and cache share.](docs/images/cost-and-tokens.png)

**The cache saved more than was spent:** $6.30 against $3.50.

### Watch the quality

![Grafana: 14% not found, 26% of final answers sent back, 5.3 steps per run, 4 guard trips, and charts of guard trips and tool calls.](docs/images/quality-and-safety.png)

**26% of the final answers were sent back by the checks.** Is the prompt unclear, or is a rule too strict?

[Observability](#observability) has the alerts, the objectives and the settings.

## Inside an agent

![The application layer with HTTP controllers and Slack events calls the domain. The infrastructure layer with Claude, GitHub, Postgres and Slack plugs into it. The domain holds the rules.](docs/images/inside-an-agent.svg)

One Spring Boot service, one Gradle module, always the same three layers. ArchUnit rules check them in every build.

## How we know it works

![Three stages. make fast after every change and make check before every merge are free. Evals on the real model run when a prompt, model or tool changes, and cost money.](docs/images/checks.svg)

Claude's replies are recorded once and replayed, so tests are free and always the same. [Evals](#evals) ask the real model.

## Quick start

You need Docker with Compose, and an [Anthropic API key](https://platform.claude.com/). **Questions and digests call a paid model.** The research assistant can use a [free option](agents/research/README.md#start-it) instead.

```sh
export ANTHROPIC_API_KEY=...
docker compose up --build -d --wait
```

The first build takes a few minutes. Every port is bound to `127.0.0.1`.

| Service | Address |
| --- | --- |
| Research assistant | `http://localhost:8080` |
| Stablecoin news desk | `http://localhost:8081` |
| Team Slack agent | `http://localhost:8082` |
| Regulation assistant, with its web page | `http://localhost:8083` |
| Study coach | `http://localhost:8084` |
| Grafana (no login) | `http://localhost:3000` |
| Postgres | `localhost:5432` |

Ask the research assistant a question:

```sh
curl -s localhost:8080/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"What is the exchange rate from euros to Japanese yen today?"}'
```

Ask the news desk for a digest of a hand-written sample day:

```sh
curl -s localhost:8081/v1/digests -H 'Content-Type: application/json' -d '{"date":"2026-02-10"}'
```

Each response carries an `outcome` and a `runId`. An answered one also carries the report or digest with its citations. The codes for everything else are in each agent's `ERRORS.md`.

The Slack agent starts without Slack tokens but stays disconnected. [Its README](agents/repodesk/README.md#start-it) explains the Slack app, the tokens, and which data leaves Slack. The news desk needs a Slack app of its own to send digests ([set it up](agents/newsdesk/README.md#set-it-up)).

```sh
docker compose down      # stop, keep the data
docker compose down -v   # stop, delete traces, metrics and tables
```

## Configuration

These variables are read from your shell by `compose.yaml`. Each agent's own settings are in its README and `application.yml`.

| Variable | Used by | Default | Purpose |
| --- | --- | --- | --- |
| `ANTHROPIC_API_KEY` | All agents | | Access to Claude |
| `CHAT_MODEL` | Research assistant | `anthropic` | Model provider. In the stack, `openai` selects NVIDIA's hosted API. The news desk and the Slack agent run on Claude only |
| `NVIDIA_API_KEY` | Research assistant | | Key for `CHAT_MODEL=openai` |
| `SLACK_APP_TOKEN`, `SLACK_BOT_TOKEN` | Team Slack agent | | Slack connection. Set both or neither |
| `NEWSDESK_SLACK_APP_TOKEN`, `NEWSDESK_SLACK_BOT_TOKEN`, `NEWSDESK_SLACK_CHANNEL` | News desk | | Its own Slack app and its channel. Slack is on when all three are set ([how](agents/newsdesk/README.md#set-it-up)) |
| `NEWSDESK_CORPUS_DIR` | News desk | The fixture days | Full path of the folder that holds `captures/` |
| `GITHUB_READ_TOKEN` | Team Slack agent | | Fine-grained token with read access to one repository |
| `REPODESK_REPOSITORY` | Team Slack agent | `Puneethkumarck/agentlab` | The repository it answers from |
| `TYPESAFE_API_KEY` | Team Slack agent | | Message screening. Without it, only mentions are answered |
| `DATABASE_PASSWORD` | News desk, team Slack agent, regulation assistant, study coach, Postgres | `agentlab` | Database password, for local use only |

The default model is `claude-opus-5-5`, with `claude-sonnet-5-5` as the fallback. Never set `temperature`, `top_p` or `top_k`: Claude 5.x rejects them.

## Development

You need JDK 25, `make`, `python3`, and Docker for the integration tests.

| Command | What it runs | When |
| --- | --- | --- |
| `make fmt` | Formatting with Spotless | As needed |
| `make fast` | Format check, Error Prone and NullAway, unit and architecture tests, tests of the CI scripts | After every change |
| `make check` | All of `make fast`, integration and business tests, and coverage (at least 80% of lines and 70% of branches) | Before every merge |

To run one agent outside Docker, use `./gradlew :agents:research:bootRun`. The news desk, the regulation assistant and the study coach also need Postgres (`docker compose up -d --wait postgres`). The Slack agent needs [Postgres and GitHub's MCP server](agents/repodesk/README.md#start-it).

| Test level | Source set | Scope |
| --- | --- | --- |
| Unit and architecture | `src/test` | One class, and the ArchUnit rules |
| Integration | `src/integrationTest` | Adapters and Spring wiring, against WireMock or Testcontainers |
| Business | `src/businessTest` | The whole agent, with scripted or recorded model replies |

**No test calls a paid API.** The build removes provider keys from every test's environment.

## Evals

A model's behaviour is measured, not asserted, so evals run outside both gates. Each has a pass-rate threshold and a cost cap. They need `ANTHROPIC_API_KEY`, cost money, and are skipped without the key.

| Agent | Command | Latest recorded result | Details |
| --- | --- | --- | --- |
| Research assistant | `./gradlew :agents:research:eval` | 15 of 15 cases, about $0.019 per question (2026-12-18) | [Results](agents/research/evals/results.md) |
| Stablecoin news desk | `./gradlew :agents:newsdesk:eval` | `chain`, `route`, `parallel`, `orchestrator-workers`, `evaluator-optimizer` and `baseline`: 7 of 7 hand-written days each, $0.02 to $0.04 per digest (2026-12-19 and 2026-12-21) | [Results](agents/newsdesk/evals/fixture-days-results.md) |
| Team Slack agent | `./gradlew :agents:repodesk:eval` | 29 of 30 questions and 2 of 2 attacks, about $0.07 per answer (2026-12-20, prompt v13) | [Results](agents/repodesk/evals/results.md) |
| Regulation assistant | `./gradlew :agents:regulation:eval` | `graph`, `langgraph` and `search` 49 of 49 questions, `one-search` 25 of 49, each run three times, about $0.04 per question (2026-12-22 and 2026-12-23). With Japan's act, `graph` 61 of 61 (2026-12-24) | [Comparison](agents/regulation/evals/comparison.md), [with Japan](agents/regulation/evals/with-japan.md) |
| Study coach | `./gradlew :agents:coach:eval` | 25 of 27 scenarios and 7 of 7 attacks, about $0.02 per turn (2026-12-22, prompt v3) | [Results](agents/coach/evals/results.md) |

These are small datasets, and a full score on them does not promise the same on new questions. A separate model also judges whether answers are backed by their sources. That judge is not calibrated yet, so its verdicts are reported and gate nothing. Each agent's README lists its known failure modes.

A pull request that changes a prompt, model or tool runs the eval and commits the new results.

## Observability

Every run is one trace, with its model calls, tool calls, tokens, cost and outcome. The local stack sends traces, logs and metrics to Grafana over OTLP.

The dashboard is at `http://localhost:3000/d/agentlab-agents`. [See what happens](#see-what-happens) walks through it.

- **Alerts:** the rules cover success rate, latency, errors, cost, the circuit breaker and silent agents. They show in Grafana and are sent nowhere else.
- **Objectives:** by default, 95% of runs succeed and p95 stays within 60 seconds. An agent can set its own.

See [how to find a run](agents/research/README.md#find-the-run-in-grafana) and [what is recorded](agents/research/README.md#observability). Outside the stack, set `AGENTLAB_OTLP_ENABLED=true` and `OTEL_EXPORTER_OTLP_ENDPOINT`.

## Security

**The agents have no user authentication** ([ADR-0001](docs/adr/0001-departures-from-base-engineering-standards.md)). Do not expose their ports to a network you do not trust.

- **Threat models:** each agent has one: [research assistant](agents/research/THREAT-MODEL.md), [news desk](agents/newsdesk/THREAT-MODEL.md), [Slack agent](agents/repodesk/THREAT-MODEL.md), [regulation assistant](agents/regulation/THREAT-MODEL.md), [study coach](agents/coach/THREAT-MODEL.md).
- **Untrusted text:** requests and everything a tool fetches are treated as data, never as instructions. The guards are pattern checks, so containment is the main defence: tools are read-only, and ways out are few and fixed.
- **Secrets:** they come from environment variables and never enter a prompt. The build fails when a CI workflow holds a hardcoded key.
- **Audit:** every guard decision and run stop is logged with its run ID, without the checked text.

## CI and dependency updates

| Workflow | Trigger | What it does |
| --- | --- | --- |
| [`check`](.github/workflows/check.yml) | Push, pull request to `main` | `make fast` on a push, `make check` on a pull request. Uses no secrets |
| [`eval`](.github/workflows/eval.yml) | Nightly on `main`, manual | The research assistant's eval, with results in the job summary and Slack |
| [`ci-alert`](.github/workflows/ci-alert.yml) | After `check` on `main` | Tells Slack when `main` breaks and when it recovers |

[Renovate](.github/renovate.json5) opens dependency updates on Mondays and merges none of them.

## Repository layout

```text
agents/
  research/         agent 1, research assistant
  newsdesk/         agent 2, stablecoin news desk
  repodesk/         agent 3, team Slack agent
  regulation/       agent 4, regulation assistant
  coach/            agent 5, study coach
platform-core/      runs, budgets, guards, model access, telemetry
platform-eval/      eval runner, graders and groundedness judge
platform-slack/     the line to Slack, calls with retries and escaping, for agents in Slack
platform-test/      ArchUnit rules, model stubs and recordings, shared Postgres
observability/      Grafana dashboard and alert rules
openspec/           specs of current behaviour, and past changes
docs/               architecture, decisions, working rules, upstream reports and the drawings of the READMEs
compose.yaml        the local stack
```

## Documentation

| Topic | Where |
| --- | --- |
| Domain language, per context | [`CONTEXT-MAP.md`](CONTEXT-MAP.md) |
| Platform architecture | [`docs/architecture`](docs/architecture/README.md) |
| Architecture decisions | [`docs/adr`](docs/adr), and `docs/adr` in an agent's folder |
| Specs of current behaviour | [`openspec/specs`](openspec/specs) |
| Commands, gates and the work loop | [`docs/agents/harness.md`](docs/agents/harness.md) |
| Lessons from earlier work | [`docs/agents/learnings.md`](docs/agents/learnings.md) |
| Defects found in libraries | [`docs/upstream`](docs/upstream/README.md) |
| Error codes | [Research](agents/research/ERRORS.md), [news desk](agents/newsdesk/ERRORS.md), [Slack agent](agents/repodesk/ERRORS.md), [regulation assistant](agents/regulation/ERRORS.md), [study coach](agents/coach/ERRORS.md) |

## Contributing

Work is tracked in [GitHub Issues](https://github.com/Puneethkumarck/agentlab/issues), and much of it is done by coding agents under the rules in [`AGENTS.md`](AGENTS.md).

1. Start from an issue, on a branch of its own.
2. Write the test first. In a new module, the ArchUnit test comes before any production code.
3. Keep `make fast` green, and pass `make check` before the merge.
4. Open a pull request whose description starts with `Closes #<issue>`.

A decision that is hard to reverse gets an ADR.

## License

AgentLab is released under the [MIT License](LICENSE).
