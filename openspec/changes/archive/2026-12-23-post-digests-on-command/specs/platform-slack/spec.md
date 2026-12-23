# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: Tokens stay secret
The settings SHALL NOT show a token when printed. With only one token set, startup SHALL fail with a message that names the missing one, unless the agent declares Slack optional.

#### Scenario: Settings printed
- **WHEN** the settings are turned into text
- **THEN** neither token is in it

#### Scenario: Slack needed and one token missing
- **WHEN** an agent that needs Slack has only one token
- **THEN** startup fails and names the other one
