## Why

The agents that tests start listen on all addresses at a random port. macOS can give them a port on which another program already listens on `127.0.0.1`; the test's request to `localhost` then reaches that program and the test fails with an odd reply. It cost a check in #312 and in #385. Only three helpers of the regulation assistant bind to `127.0.0.1` so far (#398).

## What Changes

- `platform-test` gives every agent started with it on the classpath the address `127.0.0.1`: `@SpringBootTest` classes, agents a fixture starts, and the eval and recording programs.
- `platform-test` refuses the start of an agent whose settings name an address other than a loopback one.
- The shared WireMock server and the others that tests start bind to `127.0.0.1` as well.
- The settings that `OtherVariant` and `BranchingAgent` make for themselves go away.
- The entry on #312 in `docs/agents/learnings.md` is deleted.

## Capabilities

### New Capabilities

- `test-agents`: how an agent that a test starts listens.

### Modified Capabilities

None.

## Impact

`platform-test`, two fixtures of the regulation assistant, `docs/agents/learnings.md`. Production settings do not change: no agent has `platform-test` on its own classpath.
