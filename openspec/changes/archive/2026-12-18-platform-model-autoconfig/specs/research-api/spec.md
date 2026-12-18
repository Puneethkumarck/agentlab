## MODIFIED Requirements

### Requirement: Fallback model per provider
Each provider SHALL have a pinned fallback model ID in config (`agentlab.model.fallback-ids`: `claude-sonnet-5-5` for Anthropic, `qwen3:4b` for Ollama, and under the `nvidia` profile `nvidia/nemotron-3.5-lightning-30b-a3b` for the OpenAI-compatible provider); a selected provider without one SHALL fail at startup. Fallback requests SHALL follow the same request shape as primary ones, with the fallback model ID.

#### Scenario: Fallback request to Anthropic
- **WHEN** a question falls back under the default provider
- **THEN** the fallback request has model `claude-sonnet-5-5`, `max_tokens`, `output_config.effort`, `tool_choice` `auto` and the same tools

#### Scenario: No fallback ID
- **WHEN** the service starts with a provider that has no fallback model ID
- **THEN** startup fails naming `agentlab.model.fallback-ids`
