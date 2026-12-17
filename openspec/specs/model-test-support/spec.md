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

### Requirement: Stubs keyed on the requested model
The Anthropic stubs SHALL script a conversation or a lasting failure for one model ID, matched on the request's `model`, so a primary and a fallback model can answer differently in one test, and SHALL build a refusal reply and a reply that starts with a thinking block.

#### Scenario: Primary fails, fallback scripted
- **WHEN** the primary model is stubbed to fail with 500 and the fallback model to answer two replies
- **THEN** every request for the primary gets 500 and successive requests for the fallback get the two replies in order

#### Scenario: Refusal reply
- **WHEN** a test builds a refusal reply
- **THEN** its body has empty content, `stop_reason` `refusal` and a `stop_details` of type `refusal`

### Requirement: Empty reply stub
`AnthropicStubs.emptyReply()` SHALL give a Messages API body with `"content": []`, `"stop_reason": "end_turn"` and 0 output tokens, for tests of a reply that carries nothing.

#### Scenario: Empty end_turn body
- **WHEN** a test reads `emptyReply()`
- **THEN** its `content` is an empty array, its `stop_reason` is `end_turn` and its `usage.output_tokens` is 0

### Requirement: Stubbed reply with cache usage
The Anthropic stubs SHALL build, from any scripted reply, a copy whose usage reports given cache-read and cache-write token counts, so a test can script the replies of a cached conversation.

#### Scenario: Cache-read tokens reported
- **WHEN** a test builds a reply with 2,000 cache-read and 0 cache-write tokens
- **THEN** its `usage` has `cache_read_input_tokens` 2000 and `cache_creation_input_tokens` 0, and the rest of the reply is unchanged
