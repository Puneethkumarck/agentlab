# Checkpoints in Postgres, behind a `platform-core` port

AG-L9 asks that runs longer than the request timeout keep a checkpoint at each step, so they resume instead of paying again. Agent 2's parallel variant makes one model call per feed item, about 450 for a full news day, so a run may outlast the API timeout; the first traces will measure it. We store checkpoints in Postgres, through a port in `platform-core` that every agent uses, keyed by agent, a request key the agent supplies (for agent 2, the news day with its items, and the variant), and the model and prompt versions, so a resume never mixes versions. A checkpoint is written after each stage and after each finished call in a fan-out.

A client resumes by sending the same request again: if an unfinished checkpoint matches, the run resumes and its reply names the earlier run. A request marked fresh never resumes; the eval and the recording task always send it, so a stale checkpoint never shortens an eval run's cost or latency. The platform's tables hold checkpoints only: a run's history stays its trace (ADR-0002). An agent may keep its finished results in a table of its own: the news desk stores each answered or "not found" digest under the same request key and returns it when the same request comes again, except to a fresh one.

Flyway creates and changes the table, from numbered SQL files kept in `platform-core` beside the adapter. They have their own location and history table, so an agent's migrations never clash with the platform's. Only an agent that configures a database runs them; the research assistant still starts without one.

One exception: a variant of the regulation assistant saves its runs in LangGraph4j's own store, because the owner wants to learn it ([its ADR](../../agents/regulation/docs/adr/0004-a-variant-on-langgraph4j-that-saves-its-runs.md)).

## Considered options

- **JSON files on local disk.** Simpler, but lost with the container and of no use to later agents. Rejected.
- **An explicit `POST /runs/{id}/resume`.** Clearer, but a client that timed out would have to learn a second call. Rejected for re-sending the same request.
- **Liquibase.** Its rollback and support for several databases buy nothing on one Postgres. Rejected for plain SQL.
- **`CREATE TABLE IF NOT EXISTS` at startup.** Nothing to add, but the first column change is by hand. Rejected.

## Consequences

- A client retry can arrive while the first run is still going, so only one run at a time may hold a request key; the second gets a typed error, not a parallel run. The hold is a lease, renewed at each checkpoint write, so a crashed run's key frees itself and a run that lost its lease can no longer write.
- Agent 2 brings the repo's first datasource; the plan's pgvector store for agents 4 and 5 (ADR-0001, "Postgres with pgvector") joins the same Postgres.
- Tests run Postgres through Testcontainers, which `platform-test` already declares.
