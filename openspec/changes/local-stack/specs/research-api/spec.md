## ADDED Requirements

### Requirement: Health endpoints
The research service SHALL expose `/actuator/health` and the readiness probe `/actuator/health/readiness` over HTTP, each answering `UP` with status 200 once the service has started, whichever provider `CHAT_MODEL` selects. Neither SHALL call the model or a tool API.

#### Scenario: Healthy on the default provider
- **WHEN** the started service is asked for `/actuator/health` and `/actuator/health/readiness`
- **THEN** both answer 200 with status `UP`

#### Scenario: Healthy with the model server unreachable
- **WHEN** the service starts with `CHAT_MODEL=ollama`, its Ollama server unreachable, and is asked for `/actuator/health/readiness`
- **THEN** it answers 200 with status `UP`

### Requirement: No beans for providers it does not use
The research service SHALL create no OpenAI-compatible client or model bean unless `CHAT_MODEL=openai`, so it starts with no OpenAI key when the provider is Anthropic or Ollama.

#### Scenario: Anthropic without an OpenAI key
- **WHEN** the service starts on the default provider
- **THEN** its context holds no bean from Spring AI's OpenAI package

#### Scenario: Ollama without an OpenAI key
- **WHEN** the service starts with `CHAT_MODEL=ollama`
- **THEN** its context holds no bean from Spring AI's OpenAI package

## MODIFIED Requirements

### Requirement: Provider selection
`CHAT_MODEL` SHALL select the chat provider, compared case-insensitively, defaulting to Anthropic. Each provider SHALL have its own pinned model ID in config (`claude-opus-5-5` for Anthropic, `qwen3:8b` for Ollama, and under the `nvidia` profile `qwen/qwen4-35b-a3b` for the OpenAI-compatible provider pointed at NVIDIA's API); a provider without one SHALL fail at startup.

#### Scenario: Default provider
- **WHEN** the service starts without `CHAT_MODEL`
- **THEN** the chat model is Anthropic's and requests use `claude-opus-5-5`

#### Scenario: Ollama selected
- **WHEN** the service starts with `CHAT_MODEL=ollama`
- **THEN** the chat model is Ollama's and requests use `qwen3:8b`, not the Anthropic model ID

#### Scenario: NVIDIA selected
- **WHEN** the service starts with `CHAT_MODEL=openai` and the `nvidia` profile
- **THEN** the chat model is the OpenAI-compatible one, requests go to NVIDIA's API with `qwen/qwen4-35b-a3b`, and after three retries on 429 or 5xx it falls back to `nvidia/nemotron-3.5-lightning-30b-a3b`
