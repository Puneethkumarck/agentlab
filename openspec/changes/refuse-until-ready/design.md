## Context

`CorpusLoader` is an `ApplicationRunner`. Spring Boot opens the port before the runners and reports `ACCEPTING_TRAFFIC` after them, so its readiness state already says exactly whether the laws are stored. The health endpoint shows the same state.

## Goals / Non-Goals

**Goals:** a caller who does not wait for readiness gets an honest reply.

**Non-Goals:** `/v1/acts` and `/v1/searches`, which cost nothing and are not part of #337. Holding a question back until the laws are stored.

## Decisions

**The controller asks `ApplicationAvailability`** before it hands the question over. Turning the database's "no data" error into a 503 was rejected: it covers one variant only, and it would hide a corpus that goes missing later. The local commands and the eval do not pass the controller, and run after the start anyway.

**The checks of the request's fields come first,** as everywhere, so a blank question is not told to try again. What the handler checks comes after: an act that is not held cannot be known before the laws are stored, and a `savedRunId` for a variant that saves no runs is refused on the next try.

**`Retry-After: 5` is a constant.** Storing the laws takes seconds, and a client that is too early is told again.

**The alternative, loading before the port opens,** needs no error code, but callers get "connection refused" and the health endpoint cannot answer while the laws load.

## Risks / Trade-offs

- While the agent shuts down it refuses traffic too, so a question that arrives in that moment gets the same reply. Its reason is then wrong, but its advice is right.
