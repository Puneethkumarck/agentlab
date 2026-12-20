# AgentLab

AgentLab is a monorepo of AI agents built to production standards with Java and Spring AI. Every agent runs within hard limits, cites what it read, defends against untrusted text, leaves one trace per run, and is measured by evals. Thirteen agents are planned and three are built. The work that all of them need lives once, in a shared platform.

**Stack:** Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Claude · Postgres with pgvector · OpenTelemetry and Grafana · Gradle. Exact versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Contents

- [Agents](#agents)
- [Architecture](#architecture)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [Development](#development)
- [Evals](#evals)
- [Observability](#observability)
- [Security](#security)
- [CI and dependency updates](#ci-and-dependency-updates)
- [Repository layout](#repository-layout)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

## Agents

| # | Agent | What it does | Interface | State |
| --- | --- | --- | --- | --- |
| 1 | [Research assistant](agents/research/README.md) | Answers one factual question from Wikipedia, Open-Meteo and Frankfurter, with citations | `POST /v1/questions` | Built, with two interchangeable agent loops |
| 2 | [Stablecoin news desk](agents/newsdesk/README.md) | Turns one captured day of news feeds into a digest of stablecoin and payments stories | `POST /v1/digests` | One of six planned variants built (`baseline`) |
| 3 | [Team Slack agent](agents/repodesk/README.md) | Answers a team's questions in Slack threads from its GitHub repository, with links to the sources | Slack (Socket Mode) | Built; see its [go-live checklist](agents/repodesk/docs/go-live.md) before use |
| 4–13 | Planned | | | Not started |

## Architecture

```mermaid
flowchart LR
  client([HTTP client])
  slack([Slack])

  subgraph agents [Agents]
    research[Research assistant]
    newsdesk[Stablecoin news desk]
    repodesk[Team Slack agent]
  end

  core[platform-core<br/>budgets, guards, fallback,<br/>prompts, telemetry]
  claude[Claude API]
  sources[Wikipedia, Open-Meteo,<br/>Frankfurter]
  corpus[(News corpus)]
  mcp[GitHub MCP server<br/>read-only]
  jev[TypeSafe Jev<br/>message screening]
  postgres[(Postgres)]
  lgtm[Grafana LGTM]

  client --> research
  client --> newsdesk
  slack <--> repodesk
  research --> sources
  newsdesk --> corpus
  repodesk --> mcp
  repodesk --> jev
  repodesk --> postgres
  agents -- built on --> core
  core --> claude
  core -- OTLP --> lgtm
```

Each agent is one Spring Boot service and one Gradle module. Inside, it is hexagonal: `domain` holds the rules and ports and never imports Spring AI or a provider SDK, `application` holds entry points, and `infrastructure` holds adapters. Shared ArchUnit rules check this in every build.

What `platform-core` gives every agent:

| Capability | What it does |
| --- | --- |
| Bounded runs | Each run has a limit on steps, tokens and time, and ends with exactly one named outcome. Two identical steps in a row stop a tool loop |
| Model resilience | Retries with backoff, a circuit breaker and a pinned fallback model |
| Validated answers | Replies are typed and checked by code, with at most one repair |
| Guardrails | Input and output guards that fail closed, fences around untrusted text, and masking of personal data and secrets |
| Versioned prompts | Prompts are files with a version, and each run records the versions it used |
| Cost and telemetry | Tokens and US dollars per run, as traces, metrics and one summary log line |

The words used here (run, step, stage, guard trip) are defined in the [platform's glossary](platform-core/CONTEXT.md).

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

The Slack agent starts without Slack tokens but stays disconnected. [Its README](agents/repodesk/README.md#start-it) explains the Slack app, the tokens, and which data leaves Slack.

```sh
docker compose down      # stop, keep the data
docker compose down -v   # stop, delete traces, metrics and tables
```

## Configuration

These variables are read from your shell by `compose.yaml`. Each agent's own settings are in its README and `application.yml`.

| Variable | Used by | Default | Purpose |
| --- | --- | --- | --- |
| `ANTHROPIC_API_KEY` | All agents | | Access to Claude |
| `CHAT_MODEL` | Research assistant | `anthropic` | Model provider. In the stack, `openai` selects NVIDIA's hosted API. The other two agents run on Claude only |
| `NVIDIA_API_KEY` | Research assistant | | Key for `CHAT_MODEL=openai` |
| `SLACK_APP_TOKEN`, `SLACK_BOT_TOKEN` | Team Slack agent | | Slack connection. Set both or neither |
| `GITHUB_READ_TOKEN` | Team Slack agent | | Fine-grained token with read access to one repository |
| `REPODESK_REPOSITORY` | Team Slack agent | `Puneethkumarck/agentlab` | The repository it answers from |
| `TYPESAFE_API_KEY` | Team Slack agent | | Message screening. Without it, only mentions are answered |
| `DATABASE_PASSWORD` | Team Slack agent, Postgres | `agentlab` | Database password, for local use only |

The default model is `claude-opus-5-5`, with `claude-sonnet-5-5` as the fallback. Never set `temperature`, `top_p` or `top_k`: Claude 5.x rejects them.

## Development

You need JDK 25, `make`, `python3`, and Docker for the integration tests.

| Command | What it runs | When |
| --- | --- | --- |
| `make fmt` | Formatting with Spotless | As needed |
| `make fast` | Format check, Error Prone and NullAway, unit and architecture tests, tests of the CI scripts | After every change |
| `make check` | All of `make fast`, integration and business tests, and coverage (at least 80% of lines and 70% of branches) | Before every merge |

To run one agent outside Docker, use `./gradlew :agents:research:bootRun`. The Slack agent also needs [Postgres and GitHub's MCP server](agents/repodesk/README.md#start-it).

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
| Stablecoin news desk | `./gradlew :agents:newsdesk:eval` | `baseline`: 7 of 7 hand-written days, about $0.02 per digest (2026-12-19) | [Results](agents/newsdesk/evals/fixture-days-results.md) |
| Team Slack agent | `./gradlew :agents:repodesk:eval` | 22 of 24 questions and 2 of 2 attacks, about $0.07 per answer (2026-12-20, prompt v12) | [Results](agents/repodesk/evals/results.md) |

These are small datasets, and a full score on them does not promise the same on new questions. A separate model also judges whether answers are backed by their sources. That judge is not calibrated yet, so its verdicts are reported and gate nothing. Each agent's README lists its known failure modes.

A pull request that changes a prompt, model or tool runs the eval and commits the new results.

## Observability

Every run is one trace, with its model calls, tool calls, tokens, cost and outcome. The local stack sends traces, logs and metrics to Grafana over OTLP.

- **Dashboard:** `http://localhost:3000/d/agentlab-agents` compares the agents on success, speed, cost, quality and safety.
- **Alerts:** the rules cover success rate, latency, errors, cost, the circuit breaker and silent agents. They show in Grafana and are sent nowhere else.
- **Objectives:** by default, 95% of runs succeed and p95 stays within 60 seconds. An agent can set its own.

See [how to find a run](agents/research/README.md#find-the-run-in-grafana) and [what is recorded](agents/research/README.md#observability). Outside the stack, set `AGENTLAB_OTLP_ENABLED=true` and `OTEL_EXPORTER_OTLP_ENDPOINT`.

## Security

**The agents have no user authentication** ([ADR-0001](docs/adr/0001-departures-from-base-engineering-standards.md)). Do not expose their ports to a network you do not trust.

- **Threat models:** each agent has one: [research assistant](agents/research/THREAT-MODEL.md), [news desk](agents/newsdesk/THREAT-MODEL.md), [Slack agent](agents/repodesk/THREAT-MODEL.md).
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
platform-core/      runs, budgets, guards, model access, telemetry
platform-eval/      eval runner, graders and groundedness judge
platform-test/      ArchUnit rules, model stubs and recordings, shared Postgres
observability/      Grafana dashboard and alert rules
openspec/           specs of current behaviour, and past changes
docs/               decisions, working rules and upstream reports
compose.yaml        the local stack
```

## Documentation

| Topic | Where |
| --- | --- |
| Domain language, per context | [`CONTEXT-MAP.md`](CONTEXT-MAP.md) |
| Architecture decisions | [`docs/adr`](docs/adr), and `docs/adr` in an agent's folder |
| Specs of current behaviour | [`openspec/specs`](openspec/specs) |
| Commands, gates and the work loop | [`docs/agents/harness.md`](docs/agents/harness.md) |
| Lessons from earlier work | [`docs/agents/learnings.md`](docs/agents/learnings.md) |
| Defects found in libraries | [`docs/upstream`](docs/upstream/README.md) |
| Error codes | [Research](agents/research/ERRORS.md), [news desk](agents/newsdesk/ERRORS.md), [Slack agent](agents/repodesk/ERRORS.md) |

## Contributing

Work is tracked in [GitHub Issues](https://github.com/Puneethkumarck/agentlab/issues), and much of it is done by coding agents under the rules in [`AGENTS.md`](AGENTS.md).

1. Start from an issue, on a branch of its own.
2. Write the test first. In a new module, the ArchUnit test comes before any production code.
3. Keep `make fast` green, and pass `make check` before the merge.
4. Open a pull request whose description starts with `Closes #<issue>`.

A decision that is hard to reverse gets an ADR.

## License

AgentLab is released under the [MIT License](LICENSE).
