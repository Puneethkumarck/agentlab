# model-test-support Specification

## Purpose

Lets agent tests script model conversations, in process or over HTTP, so no test needs a paid API and every request the agent sent can be checked.

## Requirements

### Requirement: Scripted chat model
`platform-test` SHALL provide a `ChatModel` fake that returns scripted responses in order and records every prompt it received.

#### Scenario: Two scripted turns
- **WHEN** a fake scripted with a tool call and then text is called twice
- **THEN** it returns the tool call, then the text, and holds both prompts

#### Scenario: Script exhausted
- **WHEN** it is called more often than it has responses
- **THEN** it fails with an error saying the script is exhausted

### Requirement: Scripted Anthropic conversations over HTTP
`platform-test` SHALL provide a WireMock server on a dynamic port, shared per test JVM, and stubs that answer successive Messages API calls with scripted responses and expose the request bodies received.

#### Scenario: Successive responses
- **WHEN** a conversation of two scripted responses is stubbed and the endpoint is called twice
- **THEN** the first call gets the first response and the second call the second

#### Scenario: Request bodies read back
- **WHEN** a test asks for the Messages API requests received
- **THEN** it gets their JSON bodies in order
