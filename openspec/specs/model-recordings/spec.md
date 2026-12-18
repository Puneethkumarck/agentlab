# model-recordings Specification

## Purpose

TBD - created by archiving change recorded-model-replies. Update Purpose after archive.

## Requirements

### Requirement: Recording file
A model recording SHALL be one JSON file per scenario holding the scenario's ID, the question, the model ID and the date it was recorded, and the raw `/v1/messages` response bodies in the order the model sent them. The model ID SHALL be read from the bodies' `model` field, not from configuration.

#### Scenario: Stamped from the replies
- **WHEN** a scenario is recorded on 2026-12-18 and both replies name `claude-opus-5-5`
- **THEN** its file names `claude-opus-5-5` and `2026-12-18` and holds both bodies in order

#### Scenario: Reply without a model
- **WHEN** a reply has no `model` field
- **THEN** no recording is written and the reason says a reply names no model

#### Scenario: Replies from two models
- **WHEN** a scenario's replies name two different models
- **THEN** no recording is written for it and the reason names both models

### Requirement: Capture at the wire
The recorder SHALL capture response bodies at the HTTP level, through a proxy between the agent and the Messages API, so the recording holds the bytes the API sent and a parsing change in Spring AI or the SDK is tested against them. Only `200` responses to `/v1/messages`, with or without a query string, SHALL be captured; a gzip-compressed body SHALL be read uncompressed.

#### Scenario: Proxy to a stand-in API
- **WHEN** the proxy forwards two calls to a stand-in API that answers with two bodies
- **THEN** it returns both bodies, as JSON, in the order the calls were made

### Requirement: Nothing that identifies the account
A recording SHALL hold no API key, auth header, organization or account ID, or request ID. Headers SHALL never be written, and each body's message ID SHALL be replaced by a stable placeholder.

#### Scenario: Message ID scrubbed
- **WHEN** a captured body has the ID `msg_01AbC`
- **THEN** the recording's body has the ID `msg_recorded_1` and otherwise equals the captured body

#### Scenario: Committed recordings scanned
- **WHEN** a committed recording holds `sk-ant-`, `x-api-key`, `anthropic-organization-id`, `request-id` or a `req_` ID
- **THEN** a unit test fails naming the file

### Requirement: Replay in sequence
`AnthropicStubs.replay` SHALL serve a recording's bodies in sequence, one per model call, without matching on the request body, so a prompt or tool-description edit does not break replay.

#### Scenario: Prompt edited after recording
- **WHEN** a recording made before a system-prompt edit is replayed
- **THEN** the model calls get the recorded bodies in order

### Requirement: Key-gated refresh task
`platform-test` SHALL provide a Gradle script that registers `recordModelReplies` as a `JavaExec`. It SHALL run only when invoked by name, SHALL be skipped with a message when `ANTHROPIC_API_KEY` is unset or blank, and SHALL NOT be a dependency of `make fast` or `make check` (AG-X6, AG-E12). The fast gate SHALL compile the recorder.

#### Scenario: No key
- **WHEN** `recordModelReplies` is invoked without `ANTHROPIC_API_KEY`
- **THEN** it is skipped and logs that the key is needed

#### Scenario: Not in a gate
- **WHEN** the task graphs of `fast` and `check` are listed
- **THEN** neither holds `recordModelReplies`
