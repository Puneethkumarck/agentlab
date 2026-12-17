## ADDED Requirements

### Requirement: Empty reply stub
`AnthropicStubs.emptyReply()` SHALL give a Messages API body with `"content": []`, `"stop_reason": "end_turn"` and 0 output tokens, for tests of a reply that carries nothing.

#### Scenario: Empty end_turn body
- **WHEN** a test reads `emptyReply()`
- **THEN** its `content` is an empty array, its `stop_reason` is `end_turn` and its `usage.output_tokens` is 0
