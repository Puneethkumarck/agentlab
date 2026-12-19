## ADDED Requirements

### Requirement: Kinds of secrets
The rules for secrets SHALL find Anthropic, OpenAI and AWS keys, GitHub tokens (fine-grained ones included), Slack tokens (app-level ones included), Slack webhook addresses, private keys, bearer tokens, and values given to names such as `password` or `api_key`.

#### Scenario: Token of this agent
- **WHEN** a text holds a fine-grained GitHub token or an app-level Slack token
- **THEN** the guards refuse it, and the log shows `[SECRET]`

#### Scenario: Private key
- **WHEN** a text holds a private key
- **THEN** the whole key is replaced, not only its first line
