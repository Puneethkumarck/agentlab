# model-recordings Specification

## Purpose

How replies recorded from the real model are captured, stored and replayed, so happy-path business tests run against what the API really sent, without a paid call.

## Requirements

### Requirement: Recording file
A model recording SHALL be one JSON file per scenario holding the scenario's ID, the question, the model ID and the date it was recorded, and the raw `/v1/messages` response bodies in the order the model sent them. When the requests named their stage and input, the file SHALL also hold both beside each reply, outside the reply's body; otherwise it SHALL leave them out. The model ID SHALL be read from the bodies' `model` field, not from configuration.

#### Scenario: Stamped from the replies
- **WHEN** a scenario is recorded on 2026-12-18 and both replies name `claude-opus-5-5`
- **THEN** its file names `claude-opus-5-5` and `2026-12-18` and holds both bodies in order

#### Scenario: Reply without a model
- **WHEN** a reply has no `model` field
- **THEN** no recording is written and the reason says a reply names no model

#### Scenario: Replies from two models
- **WHEN** a scenario's replies name two different models
- **THEN** no recording is written for it and the reason names both models

#### Scenario: Stage data stored
- **WHEN** two calls carry `X-Stage: relevance` and `X-Stage-Input: items=1` and `items=2`
- **THEN** the recording holds `relevance` with `items=1` beside the first reply and `items=2` beside the second

#### Scenario: Some requests without a stage
- **WHEN** only one of two requests names a stage
- **THEN** no recording is written and the reason says so

#### Scenario: File without stage data
- **WHEN** a recording made before stage data existed is loaded and written again
- **THEN** it holds no stage data field

### Requirement: Capture at the wire
The recorder SHALL capture response bodies at the HTTP level, through a proxy between the agent and the Messages API, so the recording holds the bytes the API sent and a parsing change in Spring AI or the SDK is tested against them. Only `200` responses to `/v1/messages`, with or without a query string, SHALL be captured; a gzip-compressed body SHALL be read uncompressed.

#### Scenario: Proxy to a stand-in API
- **WHEN** the proxy forwards two calls to a stand-in API that answers with two bodies
- **THEN** it returns both bodies, as JSON, in the order the calls were made

### Requirement: Nothing that identifies the account
A recording SHALL hold no API key, auth header, organization or account ID, or request ID. No header SHALL be written except the values of `X-Stage` and `X-Stage-Input`, and each body's message ID SHALL be replaced by a stable placeholder.

#### Scenario: Message ID scrubbed
- **WHEN** a captured body has the ID `msg_01AbC`
- **THEN** the recording's body has the ID `msg_recorded_1` and otherwise equals the captured body

#### Scenario: Committed recordings scanned
- **WHEN** a committed recording holds `sk-ant-`, `x-api-key`, `anthropic-organization-id`, `request-id` or a `req_` ID
- **THEN** a unit test fails naming the file

### Requirement: Replay in sequence
`AnthropicStubs.replay` SHALL serve the bodies of a recording without stage data in sequence, one per model call, without matching on the request body, so a prompt or tool-description edit does not break replay.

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

### Requirement: Replay by stage and input
`AnthropicStubs.replay` SHALL answer each request from a recording that holds stage data with the reply recorded for the same stage and input, whatever order the requests arrive in and whatever the rest of the request says. Requests with the same stage and input SHALL get their recorded replies by occurrence, each reply exactly once, also when they arrive at the same time.

#### Scenario: Another order
- **WHEN** a recording of items 1, 2 and 3 is replayed and the requests arrive for items 3, 1 and 2
- **THEN** each gets the reply recorded for its own item

#### Scenario: Identical requests at once
- **WHEN** three identical requests arrive at the same time
- **THEN** each of the three recorded replies is served exactly once

#### Scenario: Prompt edited after recording
- **WHEN** the prompt changed since the recording
- **THEN** every request still gets its recorded reply

### Requirement: Unrecorded request fails the test
A request with no recorded reply left SHALL be answered with an error that is neither retried nor sent to the fallback model, and the test SHALL fail with a message naming the request's stage and input and which occurrence it was.

#### Scenario: Unknown input
- **WHEN** stage `relevance` asks about `items=9`, which was not recorded
- **THEN** the test fails with a message holding `relevance` and `items=9`

#### Scenario: One request too many
- **WHEN** a fourth identical request arrives and three were recorded
- **THEN** the test fails with a message naming the stage, the input and occurrence 4
