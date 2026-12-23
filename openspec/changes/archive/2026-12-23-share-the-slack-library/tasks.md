# Tasks

## 1. The module

- [x] 1.1 Rule in `platform-test`: the Slack library depends on no agent and on nothing of Spring AI; its own test shows it failing on a violation
- [x] 1.2 Module `platform-slack` with its architecture test, test-shape test and freeze store, before any production code; its `fast` task passes
- [x] 1.3 `AGENTS.md`, `README.md`, and `docs/agents/domain.md` name the library where they list the shared ones; platform ADR-0001 lists them too, and a change to an ADR waits for the owner, in an issue of its own

## 2. Text, settings and calls

- [x] 2.1 The stand-in Slack and its helpers move to the library's fixtures with their test, which passes; the team Slack agent's tests compile against them
- [x] 2.2 Escaping, with unit tests for the codes that notify, link and mention
- [x] 2.3 Settings, with today's tests for the missing token and for printing
- [x] 2.4 Calls with the two exceptions, tested against the stand-in: refused, server error, lost answer, rate limit with its wait, a wait too long
- [x] 2.5 The retry for calls Slack certainly did not take, tested for one request after a server error and success after a rate limit

## 3. The connection

- [x] 3.1 The listener interface and the connection, tested against the stand-in: refresh, lost and refused, away at start, no tokens, no acknowledgement of its own, told before closing
- [x] 3.2 The metric and the auto-configuration, tested with a listener, without one and without tokens

## 4. The team Slack agent uses it

- [x] 4.1 The listener takes over unfinished deliveries, gate and work threads; restart and reconnect tests pass
- [x] 4.2 The adapter translates the library's exceptions, with a test for each port method; its failure and logging tests pass
- [x] 4.3 The agent's copies are gone; its unit, integration and business test classes that touch Slack pass with changed imports only, checked in the diff
- [x] 4.4 Its README, `docs/` pages and threat model link to the moved classes
- [x] 4.5 `slackOnlyThroughItsLibrary` fails when a module gets the Slack client without asking for the library, and the team Slack agent's `bootJar` builds
