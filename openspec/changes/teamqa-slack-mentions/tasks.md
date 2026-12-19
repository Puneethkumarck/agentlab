## 1. Module

- [x] 1.1 `agents/teamqa` with only the ArchUnit test and the test-shape test, committed before any production code
- [x] 1.2 Slack tokens removed from the test environment, with a test that they are gone

## 2. Stand-in Slack

- [x] 2.1 A WebSocket server and Web API with one ordered log, in the module's test fixtures

## 3. The path

- [x] 3.1 Business tests: the mention, ignored messages, a slow reply, reconnects, tokens in logs; first
- [x] 3.2 Domain: which messages are taken up, the order of ⏳, reply and removal, failures
- [x] 3.3 Slack adapter, properties, listener and connection loop
- [x] 3.4 Error codes and `ERRORS.md`

## 4. Running it

- [x] 4.1 Dockerfile, `compose.yaml` and its tests, README with scopes, events and start-up
- [x] 4.2 "Thirteen agents" in `AGENTS.md` and ADR-0001, "4 and 5" in ADR-0004
