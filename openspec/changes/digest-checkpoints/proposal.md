## Why

A digest run that times out, loses its model or crashes loses every reply it paid for, and sending the request again pays for them a second time. ADR-0004 decided on checkpoints in Postgres behind a `platform-core` port; this change builds them and shows them end to end on the news desk (#98).

## What Changes

- **Platform:** a `CheckpointStore` port with a Postgres adapter on jOOQ. It gives one run at a time the hold on a request key, as a lease, and keeps the finished stage outputs of an unfinished run.
- **Platform:** a stage call that finds its output in the run's checkpoints returns it without a model call, so no workflow needs code of its own to resume.
- **Platform:** Flyway creates the tables from SQL kept in `platform-core`, in a schema and history of their own, only for an agent that switches checkpoints on.
- **News desk:** the same request after a timeout, a model outage or a crash resumes, and the reply names the earlier run in `resumedFrom`.
- **News desk:** `fresh` in the request discards an older checkpoint. The eval and the recording task always send it.
- **News desk:** a second identical request while the first runs gets 409 with `AGL-NWS-0204`.
- **BREAKING:** the news desk needs Postgres to start. Docker compose already runs one.

Not in this change: returning a stored digest (#107), and checkpoints inside a fan-out (#100, #101).

## Capabilities

### New Capabilities

- `platform-checkpoints`: the lease on a request key, what is saved, when a run resumes, and the tables.

### Modified Capabilities

- `newsdesk-digest-api`: `fresh`, `resumedFrom`, the "already running" error.
- `run-budget`: a run that starts with an earlier run's steps and tokens.
- `local-stack`: the news desk waits for Postgres and holds its host and password.

## Impact

- `platform-core`: new `checkpoint` package and auto-configuration, `RunContext`, `StageCaller`, run telemetry. JDBC, jOOQ and Flyway are optional there, so the research assistant gets none of them.
- `agents/newsdesk`: `DigestEngine`, `WorkflowDigestAdapter`, the API, configuration, the eval and the recorder, `compose.yaml`, README, ERRORS, THREAT-MODEL.
- No prompt or request changes, so the recordings and the eval row stay valid. No paid run.
