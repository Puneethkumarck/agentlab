## Why

A reader who asks for a digest that was already built pays for it, and waits for it, again (#107). ADR-0004 lets an agent keep its finished results in a table of its own.

## What Changes

- A run that ends answered or "not found" on the primary model keeps its result in the news desk's own Postgres table, under the request key of its checkpoints.
- The same request gets that result back without a model call. The body says `stored` and `builtAt`, and `runId` is the run that built it.
- A `fresh` request never reads a stored result, and replaces it when it ends well.
- Returning a stored result has a span of its own and is not counted as a run.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-api`: stored digests, two new fields in the body, and what "still running" means beside a stored digest.
- `newsdesk-digest-rules`: how a returned stored digest is traced.

## Impact

- `agents/newsdesk`: a Flyway migration, a repository port and its jOOQ adapter, `WorkflowDigestAdapter`, the response, docs. No prompt, model or request to a model changes, so no recording or eval is refreshed.
- Every response body gains `stored` and `builtAt`.
