# test-agents Specification

## Purpose

Says how an agent that a test, an eval or a recording starts listens, so that no other program on the machine answers in its place.

## Requirements

### Requirement: An agent started by a test listens on this machine's loopback address only
Every agent started with `platform-test` on its classpath SHALL listen on `127.0.0.1`, without a setting of its own. This holds in every module, for `@SpringBootTest` classes, for fixtures that start an agent, and for the eval and recording programs. The settings an agent runs with in production SHALL not change.

#### Scenario: No address named
- **WHEN** a test starts an agent without naming an address
- **THEN** the agent's address is `127.0.0.1`

#### Scenario: Built agent
- **WHEN** the built jar or image of an agent starts
- **THEN** nothing of this applies to it

### Requirement: A test cannot start an agent that listens elsewhere
The start of an agent with `platform-test` on its classpath SHALL fail when its address is any other than `127.0.0.1`, or is empty. The message SHALL name the setting and the address.

#### Scenario: All addresses
- **WHEN** a test starts an agent with `server.address=0.0.0.0`
- **THEN** the start fails, and the message names `server.address` and `0.0.0.0`

#### Scenario: Empty address
- **WHEN** a test starts an agent with an empty `server.address`, which means all addresses
- **THEN** the start fails

### Requirement: The stand-in servers of tests listen on the loopback address only
The shared WireMock server, and every other server a test starts to stand in for an outside service, SHALL listen on `127.0.0.1`, and give its clients that address and not a host name, which a client may look up as `::1`.

#### Scenario: Shared model stub
- **WHEN** a test asks for the shared WireMock server
- **THEN** it listens on `127.0.0.1`, and its base URL names that address
