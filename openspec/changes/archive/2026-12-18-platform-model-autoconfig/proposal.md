## Why

Every agent calls a model the same way: one pinned model per provider with a fallback, AG-M8 retries in one place, a circuit breaker on the primary, the Spring AI settings that keep unused model types off, and the Anthropic empty-reply workaround. Today all of that lives in `agents/research`, so the next agent would copy it. Issue #48 moves it into `platform-core`, as #45 did for observability. After this, an agent sets only its model IDs and prices.

## What Changes

- **Auto-configuration:** `platform-core` gains `com.agentlab.platform.model`, with `AgentModelAutoConfiguration`. Each bean is `@ConditionalOnMissingBean`:
  - `ModelPrices`
  - the `model-primary` circuit breaker, with its resilience4j metrics and state-change log
  - `ModelFallbackAdvisor` and its `RetryPolicy`
  - the `AnthropicHttpClientBuilderCustomizer` that installs `AnthropicEmptyReplyInterceptor`, present only when the Anthropic starter is
- **Properties:** settings move from `research.model.*` to `agentlab.model.*` (`AgentModelProperties`), with the same structure and the same startup checks on a missing ID or price. The messages now name `agentlab.model.*`.
- **`ModelErrors` is split by provider:** a rule for `RestClient` and Spring AI errors, plus one rule each for the Anthropic and OpenAI SDKs, each registered only when its SDK is on the classpath. An agent without the OpenAI starter still starts and classifies errors.
- **Platform defaults file:** `model-defaults.yml`, added below the agent's own config like `telemetry-defaults.yml`, holds:
  - `spring.ai.model.chat: ${CHAT_MODEL:anthropic}` and `none` for the other model types, `decision` included
  - the Anthropic key placeholder
  - `max-retries: 0` for Anthropic and OpenAI, plus `spring.ai.retry`
  - `agentlab.model` `provider`, `max-tokens`, `effort`, `retry` and `circuit-breaker`, at research's current values
- **Research:**
  - It keeps `agentlab.model.ids`, `fallback-ids` and `prices`, plus the `nvidia` profile's IDs, prices and endpoint.
  - It deletes `ModelResilienceConfiguration`, `ModelErrors`, `AnthropicEmptyReplyInterceptor` and `ResearchProperties.Model`. `ModelOptionsFactory`, both loop adapters and the eval read `AgentModelProperties`.
- **Docs and specs:** the README, learnings, upstream reports and specs move to the new property names. `compose.yaml` names no model property, so it is unchanged.

## Capabilities

### New Capabilities
- `platform-model-access`: the model auto-configuration, `agentlab.model.*` and the model defaults.

### Modified Capabilities
- `run-cost`: prices are read from `agentlab.model.prices`.
- `research-api`: fallback IDs are read from `agentlab.model.fallback-ids`.

## Impact

- `platform-core`: new `model` package, defaults file and auto-configuration entry; `AgentTelemetryAutoConfiguration` is ordered after the model auto-configuration; the build gains `resilience4j-micrometer` and `spring-ai-retry` (for `TransientAiException`), and the OpenAI starter as compile-only and test. Test tasks also drop `CHAT_MODEL` from their environment, so a developer's shell cannot switch a test's provider.
- `agents/research`: config classes, properties, YAML and tests.
- Research's resilience tests (`OllamaResilienceIntegrationTest`, `ModelResilienceBusinessTest`) change only in property names.
- Runtime behaviour does not change.
