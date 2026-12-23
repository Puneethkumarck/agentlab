# Proposal

## Why

The news desk will post digests to Slack (spec #341), so it needs what the team Slack agent already has: a connection that stays open, calls that are tried again safely, and escaped text. Agents do not depend on each other, and copying the code would mean two places where a mistake in the escaping can let feed text notify a channel (#345).

## What Changes

- A new shared library, `platform-slack`, holds the connection, the calls, the escaping, the settings and the connection metric.
- The team Slack agent uses it and keeps no copy. Its behaviour, settings, metric and log codes stay as they are.
- A caller can tell a message Slack clearly did not take from one whose fate is unknown, and decides itself whether to send again.
- The stand-in Slack of the tests moves to the library's test fixtures.
- An architecture rule keeps the library free of agents.
- The documents that list the shared libraries name it.

## Capabilities

### New Capabilities

- `platform-slack`: what every agent in Slack gets: a connection that renews itself, failures it can act on, and escaped text.

### Modified Capabilities

None. The requirements of `repodesk-slack-mentions` and `repodesk-operations` hold unchanged; their tests show it.

## Impact

- New module `platform-slack`; `settings.gradle`, `platform-test` (one rule).
- `agents/repodesk`: its Slack connection, client, settings and test fixtures.
- `AGENTS.md`, `README.md`, `docs/agents/domain.md`, platform ADR-0001, and pages of the team Slack agent that link to moved code.
- No new third-party dependency. No prompt changes, so no eval and no recording.
