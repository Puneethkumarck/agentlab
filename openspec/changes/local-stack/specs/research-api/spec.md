## ADDED Requirements

### Requirement: Health endpoints
The research service SHALL expose `/actuator/health` and the readiness probe `/actuator/health/readiness` over HTTP, each answering `UP` with status 200 once the service has started, whichever provider `CHAT_MODEL` selects. Neither SHALL call the model or a tool API.

#### Scenario: Healthy on the default provider
- **WHEN** the started service is asked for `/actuator/health` and `/actuator/health/readiness`
- **THEN** both answer 200 with status `UP`

#### Scenario: Healthy on Ollama
- **WHEN** the service starts with `CHAT_MODEL=ollama` and is asked for `/actuator/health/readiness`
- **THEN** it answers 200 with status `UP`, and no request reaches the model server

### Requirement: Starts without keys for providers it does not use
The research service SHALL start with only the selected provider's credentials in the environment: no OpenAI key when the provider is Anthropic or Ollama, and no key at all when it is Ollama. It SHALL create no model beans other than the selected chat model.

#### Scenario: No OpenAI key
- **WHEN** the service starts with `CHAT_MODEL=ollama` and `OPENAI_API_KEY` unset
- **THEN** it starts, and its context holds no OpenAI model bean
