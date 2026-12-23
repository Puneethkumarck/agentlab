## Context

`CorpusLoader` is an `ApplicationRunner`. Spring Boot opens the port before the runners and reports `ACCEPTING_TRAFFIC` after them, so its readiness state already says exactly whether the laws are stored. The health endpoint shows the same state.

## Goals / Non-Goals

**Goals:** a caller who does not wait for readiness gets an honest reply.

**Non-Goals:** `/v1/acts` and `/v1/searches`, which cost nothing and are not part of #337. Holding a question back until the laws are stored.

## Decisions

**The question handler asks `ApplicationAvailability`** before it looks at the question's acts or at a saved run. Turning the database's "no data" error into a 503 was rejected: it covers some variants only, and it would hide a corpus that goes missing later. The local commands and the eval ask after the start, so the check never stops them.

**What can be judged without the laws is judged first:** a blank question, or a `savedRunId` for a variant that saves no runs, is a 400 at once and is not told to try again. An act that is not held cannot be known yet, so it gets the 503.

**Logged as information, with a message of its own.** The base standards log every 5xx as an error and replace its message with the status text. The agent's ADR-0005 records this departure.

**`Retry-After: 5` is a constant.** Storing the laws takes seconds, and a client that is too early is told again.

**The alternative, loading before the port opens,** needs no error code, but callers get "connection refused" and the health endpoint cannot answer while the laws load.

## Risks / Trade-offs

- While the agent shuts down it refuses traffic too, so a question that arrives in that moment gets the same reply. Its reason is then wrong, but its advice is right.
