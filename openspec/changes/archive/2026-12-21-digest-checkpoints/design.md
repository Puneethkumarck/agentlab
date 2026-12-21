## Context

ADR-0004 fixes the store (Postgres), the port's place, the key, the lease, Flyway and that a client resumes by sending the same request again. The owner chose jOOQ on 2026-12-19. This design settles what the ADR leaves open.

## Decisions

**D1. Resume by replaying stage outputs.** A checkpoint is the JSON of one valid stage output, keyed by stage and input. The input is its numbers and a SHA-256 of the messages the stage was sent, so a saved summary never meets another grouping. `StageCaller` asks the run's checkpoints first and reads a hit through the same `StageOutput` rules as a model reply; one that no longer passes them is ignored. A workflow runs the same code whether it resumes or not. *Alternative:* a saved state per workflow; every variant would then need its own resume path.

**D2. One hold per key.** Table `run_claim` has one row per key: the holder's run ID, the lease's end, and the steps and tokens so far. Claiming is one statement that inserts the row, or takes it over when the lease has ended. No row changed means another run holds the key. `fresh` claims the same way, and deletes the older checkpoints only once it holds the key.

**D3. Every write names its holder.** Save, renew, release and delete all carry `run_id = holder` in the statement itself. A run that lost its lease changes nothing; it logs that and goes on, since its reader still waits for an answer that is being paid for.

**D4. Lease length** is the run's timeout plus a margin (`agentlab.checkpoints.lease-margin`, 2 minutes), because the timeout is checked only between calls. Each save renews it.

**D5. Releasing is not deleting.** Every ending inside the process releases the key at once. `TIMEOUT` and a model outage keep the checkpoints. Every other ending deletes them, an unexpected exception and a rejected request (500) included: the spec resumes only after a timeout, an outage or a crash. A crash runs no ending, so its lease runs out and its checkpoints stay.

**D6. A reply that crosses the timeout is kept.** The run still ends `TIMEOUT`, but a valid reply was paid for, so it is saved first, once the output guard passed it. A refused one is audited and not saved; the outcome stays `TIMEOUT`, since the first stop counts, and the next run asks that stage again. Without this the baseline, which has one call, could never resume.

**D7. What is carried over.** Steps count the calls that got a reply, so an outage does not use up the step cap. Tokens are carried as they are. Both are saved with each checkpoint and again at a resumable ending. A run resumes only when at least one usable checkpoint exists; otherwise it starts anew, carries nothing and names no earlier run.

**D8. The fallback model.** A checkpoint records the model that served it, and only those of the pinned model are resumed from. A run that switched half-way resumes from the stages before the switch.

**D9. The key** is the agent, a SHA-256 of the news day with its items and the variant, the pinned model and the variant's prompt versions.

**D10. Switched on by the agent.** The auto-configuration needs a `DataSource` and `agentlab.checkpoints.enabled=true`. The team Slack agent has a database and no use for these tables. JDBC, jOOQ and Flyway are `compileOnly` in `platform-core`.

**D11. No `Flyway` bean.** Spring Boot's own Flyway wiring backs off when one exists, which would stop an agent's own migrations. The platform runs its migration from a bean of another type, in schema `agentlab_checkpoints` with its own history table.

**D12. When Postgres fails.** Before the run, the request ends 500 with no model call, since without the claim two runs could pay for one digest. During the run, a failed save is logged and the run goes on. When the last write of a run fails, the store remembers the ending in memory, and the next claim acts on it: no wait for the lease, and no resuming from a run that ended for good. After a restart it is treated as a crash.

**D13. `fresh` reaches `DigestEngine`.** The eval and the recorder call the engine, not HTTP. They start a Testcontainers Postgres of their own, so a paid run never touches the developer's database, and stop it at the end. The issue says "when none is running"; always starting one keeps a paid run away from the developer's checkpoints.

**D14. Telemetry** reports only what this run did: carried steps are left out of its step count, and its tokens and cost come from its own calls. The run span names the earlier run.

**D15. The label tool starts lazily.** It is a second main class of the same application. Built lazily, it opens no database connection, so labelling needs no Postgres.

## Risks

- Stage outputs hold summaries of public news in Postgres. They pass the output guard before they are saved, and are deleted when the run ends for good. A crashed run that is never asked for again leaves its rows: recorded as a known limit.
- A call that outlasts the lease lets a second run start. D3 keeps their writes apart; the cost is one digest paid twice.
