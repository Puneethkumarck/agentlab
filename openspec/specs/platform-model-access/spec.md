# platform-model-access Specification

## Purpose

TBD - created by archiving change platform-model-autoconfig. Update Purpose after archive.

## Requirements

### Requirement: Model wiring from the platform
An application that depends on `platform-core` and sets only `agentlab.model.ids`, `agentlab.model.fallback-ids` and `agentlab.model.prices` (and `spring.application.name`) SHALL get `ModelPrices`, the `model-primary` circuit breaker with its metrics, and a `ModelFallbackAdvisor` from the platform. `ModelPrices` and `ModelFallbackAdvisor` SHALL back off when the application defines its own bean of that type, and the circuit breaker when it defines a bean named `modelCircuitBreaker`; another circuit breaker of the application SHALL NOT remove the model's. With the Anthropic starter present, the platform SHALL also install the empty-reply interceptor on the Anthropic HTTP client.

#### Scenario: Minimal agent
- **WHEN** an application sets only its model IDs, fallback IDs and prices
- **THEN** its context holds the platform's `ModelPrices`, circuit breaker `model-primary`, `ModelFallbackAdvisor`, the Anthropic client customizer, and `RunTelemetry`

#### Scenario: Agent's own bean
- **WHEN** the application defines its own `ModelFallbackAdvisor`
- **THEN** the platform's is not created

### Requirement: Model defaults below the agent's config
The platform SHALL add `model-defaults.yml` as a property source below the application's own config, holding `spring.ai.model.chat: ${CHAT_MODEL:anthropic}`, `none` for the embedding, decision, image, moderation and audio model types, `max-retries: 0` for the Anthropic and OpenAI clients, `spring.ai.retry.max-attempts: 0` with `on-http-codes: 429`, the Anthropic key placeholder, and `agentlab.model` `provider`, `max-tokens` (8192), `effort` (medium), `retry` (3 retries, 500 ms, ×2, 5 s) and `circuit-breaker` (50%, 10 calls, 5 minimum, 30 s).

#### Scenario: OpenAI starter without a key
- **WHEN** the minimal application runs with the OpenAI starter on its classpath and no OpenAI key
- **THEN** it starts, and `spring.ai.model.decision` resolves to `none`

#### Scenario: Agent overrides a default
- **WHEN** the application sets `agentlab.model.max-tokens`
- **THEN** its value wins over the default

### Requirement: Fail fast on missing model settings
Startup SHALL fail, whichever model beans the application replaces, when the selected provider has no pinned model ID, no fallback model ID, or no price for either, or when the agent names a screening model without an ID for that provider, a price, or an output limit above 0, with a message naming the `agentlab.model` property to set and, for an ID or a price, the model or provider. Retries SHALL be limited to 0 to 3.

#### Scenario: Missing price
- **WHEN** the selected provider's fallback model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`

#### Scenario: Missing pinned ID
- **WHEN** the selected provider has no entry in `agentlab.model.ids`
- **THEN** startup fails naming the provider and `agentlab.model.ids.<provider>`

#### Scenario: Missing screening price
- **WHEN** the agent's screening model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`

#### Scenario: Screening model for another provider only
- **WHEN** the agent names a screening model, but not for the selected provider
- **THEN** startup fails naming the provider and `agentlab.model.screening.ids.<provider>`

#### Scenario: Screening model without an output limit
- **WHEN** the agent names a screening model without `max-tokens`
- **THEN** startup fails naming `agentlab.model.screening.max-tokens`

### Requirement: Transient errors by provider
The platform SHALL classify a model failure as transient when it is a 429 or 5xx or an I/O failure from the Anthropic SDK, the OpenAI SDK, a `RestClient` or Spring AI's `TransientAiException`. The rule for a provider SDK SHALL be registered only when that SDK is on the classpath.

#### Scenario: No OpenAI SDK
- **WHEN** the OpenAI SDK is not on the classpath
- **THEN** the auto-configuration starts and a `RestClient` 503 is still transient
