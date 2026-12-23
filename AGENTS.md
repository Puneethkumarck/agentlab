# AgentLab

Thirteen production-grade Spring AI agents in one Gradle monorepo (Java 25, Spring Boot 4.2, Spring AI 2.1). Shared libraries are `platform-core`, `platform-test`, `platform-eval` and `platform-slack` (for agents in Slack only); each agent is a module under `agents/`.

## Working rules

- Never set `temperature`, `top_p` or `top_k`: Claude 5.x rejects them. The default model is `claude-opus-5-5`; `CHAT_MODEL` switches the provider (Ollama, OpenAI-compatible).
- No test calls a paid API. The Anthropic API key is used only by three key-gated tasks: the eval task (nightly on `main`, on a manual run, locally by the owner, or locally by an agent when the issue it works on says so, under that issue's cost cap), `recordModelReplies`, which refreshes the model replies business tests replay (locally, by the owner), and `savedRuns` with `branch`, which starts a new run from a step of a saved one (agent 4, locally, only by the owner).
- Test-first, through `/issue-to-pr`. In a new module, the ArchUnit test comes before any production code.
- Keep `make fast` green after every task.

## Coding harness

Checks, `make` targets, the work loop and the engineering standards are in `docs/agents/harness.md`. Run `make fast` before ending a turn and `make check` before a merge. Where a standard and an ADR in `docs/adr/` disagree, the ADR wins. `docs/agents/learnings.md` holds what earlier runs found out; read it before starting an issue.

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues for `Puneethkumarck/agentlab`, through the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

The five default labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Multi-context: `CONTEXT-MAP.md` lists one `CONTEXT.md` per agent plus a shared platform context. See `docs/agents/domain.md`.
