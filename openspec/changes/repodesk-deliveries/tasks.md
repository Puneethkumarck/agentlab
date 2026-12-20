# Tasks

## 1. Postgres for tests, the build and compose

- [ ] 1.1 Catalog entries (jOOQ, Flyway, driver) and `SharedPostgres` in `platform-test`, with a test that two databases do not see each other
- [ ] 1.2 `compose.yaml`: a pinned `postgres` service with a volume, and the agent's settings; `RepodeskComposeTest` first

## 2. The table

- [ ] 2.1 Migration, settings and the integration tests' databases; a test for the schema, its history table and another owner's migrations beside it
- [ ] 2.2 `Delivery`, its kind and status, the port `Deliveries` and its jOOQ adapter, integration test first: save once, states, offers (one of 50, the last moment, too late), unfinished rows, recorded replies, Postgres away

## 3. Recording before acknowledging

- [ ] 3.1 Handlers: receive, work, finish, fail; offers through `Deliveries`; `InMemoryOffersAdapter` goes
- [ ] 3.2 Listener and connection: save, acknowledge, work; no acknowledgement when the save fails; work when the acknowledgement fails; `AGL-RPD-0205`

## 4. Picking up

- [ ] 4.1 Stopping: no reply, no `failed`, work interrupted
- [ ] 4.2 The pick-up, with the look in the thread for an unrecorded reply

## 5. Proof end to end

- [ ] 5.1 Business tests: delivered twice, Postgres down and back, restart during a run, a screening and an accepted offer, reply posted and not recorded, offers after a restart, no text in the table
- [ ] 5.2 The evals' agent gets a database; their business tests pass

## 6. Documents

- [ ] 6.1 README, threat model, `ERRORS.md`, `CONTEXT.md` and the comments of `compose.yaml`
