# platform-slack Specification

## Purpose

Gives every agent in Slack the same connection, the same handling of failed calls and the same escaping of text, without tying it to any one agent.

## Requirements

### Requirement: The connection stays open
With both tokens set, the library SHALL connect to Slack when the agent starts and connect again when Slack asks for it or the connection is lost. A failed attempt SHALL be logged with a code the agent chooses, and repeated. Slack being away SHALL NOT stop the agent from starting.

#### Scenario: Slack asks for a new connection
- **WHEN** Slack sends `disconnect`
- **THEN** a new connection is opened before the old one is closed, and the next event reaches the agent

#### Scenario: Connection lost
- **WHEN** the socket closes and the next attempt is refused
- **THEN** the failure is logged with the agent's code, and a later attempt connects

#### Scenario: No tokens
- **WHEN** the agent starts without tokens
- **THEN** it starts, logs that it is not connected and opens no connection

### Requirement: The agent decides what an event means
The library SHALL hand each event to the agent with a way to acknowledge it, and SHALL NOT acknowledge one itself. It SHALL tell the agent when a connection is open and when it is about to stop.

#### Scenario: Event not acknowledged
- **WHEN** the agent does not acknowledge an event
- **THEN** Slack gets no acknowledgement from the library

#### Scenario: Stopping
- **WHEN** the agent stops
- **THEN** it is told before the connection closes, so that it takes no new work

### Requirement: Failures say whether Slack took the call
A failed call SHALL be reported as refused for good or as failed for a passing reason. A passing failure SHALL say whether Slack certainly did not take the call, as for a rate limit, or whether that is unknown, as for a timeout or a server error, and SHALL carry the wait Slack asked for.

#### Scenario: Rate limit
- **WHEN** Slack answers 429 with `Retry-After`
- **THEN** the failure is passing, certainly not taken, and carries that wait

#### Scenario: Lost answer
- **WHEN** Slack's answer does not arrive in time, or Slack answers with a server error
- **THEN** the failure is passing, and whether Slack took the call is unknown

#### Scenario: Refused
- **WHEN** Slack answers with an error such as `channel_not_found`
- **THEN** the failure is for good, and the call is not made again

### Requirement: The agent decides whether a call is made again
The library SHALL offer one try, up to two more tries after any passing failure, and up to two more tries only after a failure that Slack certainly did not take. It SHALL wait as long as Slack asks, up to a limit the agent sets, and SHALL fail at once when Slack asks for longer.

#### Scenario: Unknown outcome, sent at most once
- **WHEN** a call that is only repeated when certainly not taken gets a server error
- **THEN** Slack gets it once

#### Scenario: Rate limited, sent at most once
- **WHEN** the same kind of call is rate limited and the next try works
- **THEN** it succeeds

### Requirement: Text cannot act in Slack
Text that the library escapes SHALL reach people as its plain characters, whatever codes of Slack it holds.

#### Scenario: Codes in text
- **WHEN** text holds `<!channel>`, `<@U012AB3CD>` or `<https://example.com|link>`
- **THEN** its `&`, `<` and `>` are escaped, and it notifies nobody and holds no link of its own

### Requirement: Tokens stay secret
The settings SHALL NOT show a token when printed. With only one token set, startup SHALL fail with a message that names the missing one, unless the agent declares Slack optional.

#### Scenario: Settings printed
- **WHEN** the settings are turned into text
- **THEN** neither token is in it

#### Scenario: Slack needed and one token missing
- **WHEN** an agent that needs Slack has only one token
- **THEN** startup fails and names the other one

### Requirement: The library names no agent
The library SHALL depend on no agent, and an agent that does not use Slack SHALL NOT get Slack's client.

#### Scenario: Library uses an agent
- **WHEN** a class of the library depends on a class of an agent
- **THEN** the fast gate fails and names both

#### Scenario: Agent without Slack
- **WHEN** the run-time dependencies of an agent without Slack are listed
- **THEN** Slack's client is not among them

### Requirement: The agent answers commands
The library SHALL hand each slash command to the agent with its name, text, channel and reply address, and with a way to acknowledge it that can carry a note for the person who typed it. It SHALL NOT hand on who that was, and SHALL NOT show the reply address when a command is printed.

#### Scenario: Command acknowledged with a note
- **WHEN** the agent acknowledges a command with a note
- **THEN** Slack gets one acknowledgement that carries the note

### Requirement: Private replies to a command
The library SHALL send a text to a command's reply address so that only the person who typed the command sees it. A failure SHALL be reported like that of any other call, and the reply SHALL be sent again only when Slack certainly did not take it.

#### Scenario: Private reply
- **WHEN** the agent replies to a command's reply address
- **THEN** Slack gets the text there, marked for that person only

#### Scenario: Address no longer valid
- **WHEN** Slack answers the reply address with 404
- **THEN** the failure is for good, and the reply is not sent again

### Requirement: Slack can be optional
An agent SHALL be able to declare Slack optional. With any token or setting of its own missing, such an agent SHALL start, log the name of each missing one as that agent calls it, and open no connection.

#### Scenario: One token missing
- **WHEN** an agent with optional Slack has only one token
- **THEN** it starts, the log names the other one, and no connection is opened

#### Scenario: Setting of the agent missing
- **WHEN** both tokens are set and the agent names a missing setting of its own
- **THEN** the log names that setting, and no connection is opened
