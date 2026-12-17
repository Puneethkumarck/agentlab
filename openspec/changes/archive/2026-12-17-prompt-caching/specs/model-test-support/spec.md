# Spec Delta

## ADDED Requirements

### Requirement: Stubbed reply with cache usage
The Anthropic stubs SHALL build, from any scripted reply, a copy whose usage reports given cache-read and cache-write token counts, so a test can script the replies of a cached conversation.

#### Scenario: Cache-read tokens reported
- **WHEN** a test builds a reply with 2,000 cache-read and 0 cache-write tokens
- **THEN** its `usage` has `cache_read_input_tokens` 2000 and `cache_creation_input_tokens` 0, and the rest of the reply is unchanged
