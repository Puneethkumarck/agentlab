## Context

#45 moved observability into `platform-core` with `AgentTelemetryAutoConfiguration` and `TelemetryDefaultsEnvironmentPostProcessor`. Research still wires model access itself; see the proposal for the list. Learnings that apply:

- The Boot 4.2 learning: an auto-configuration that needs `MeterRegistry` names `CompositeMeterRegistryAutoConfiguration` in `afterName`, or its bean is silently absent.
- The provider-retry learning: each layer's attempts are counted per provider, and `OllamaResilienceIntegrationTest` proves the Ollama path.
- The #13 learning: start the built image once with only the selected provider's key.

## Goals / Non-Goals

**Goals:**

- An agent gets model access by depending on `platform-core` and setting its IDs, fallback IDs and prices.
- Each bean backs off when the agent defines its own.
- Research behaves exactly as before: same requests, retries, fallbacks, metrics and startup failures, with only the property names changed.

**Non-Goals:**

- `ModelOptionsFactory` (request options per provider) stays in research. The prompt cache and thinking settings it sets are agent choices.
- `@EnableResilientMethods` stays in research. It serves the tool clients' `@Retryable`, not the model.
- `spring.ai.tools.resolution.fallback` stays in research: it is a tool setting.
- No ADR or standard is edited.

## Decisions

### One package, `com.agentlab.platform.model`

| Class | Role |
| --- | --- |
| `AgentModelProperties` | `@ConfigurationProperties("agentlab.model")`, `@Validated`: `provider`, `ids`, `fallbackIds`, `maxTokens`, `effort`, `retry`, `circuitBreaker`, `prices`; `providerKey()`, `pinnedId()`, `fallbackId()`, `selectedPrices()` with the existing messages, now naming `agentlab.model.*` |
| `AgentModelAutoConfiguration` | `@AutoConfiguration(afterName = CompositeMeterRegistryAutoConfiguration)`; beans in the table below |
| `ModelErrors` | `public static boolean isTransient(Throwable)`, composed of the rules whose SDK is present |
| `AnthropicModelErrors`, `OpenAiModelErrors` | One provider's rule. Only `ModelErrors` names them, through a method reference that runs only when `ClassUtils.isPresent` found the SDK, so a missing SDK is never linked |
| `AnthropicEmptyReplyInterceptor` | Moved as is |
| `ModelDefaultsEnvironmentPostProcessor` | Adds `model-defaults.yml` last, like the telemetry defaults |

`AgentModelProperties` cannot go in `platform.run`, which is Spring-free (`AgentArchitectureRules`). Only research's infrastructure reads it, and the layer rules govern research's own packages only.

| Bean | Condition |
| --- | --- |
| `ModelPrices` | `@ConditionalOnMissingBean` |
| `CircuitBreaker modelCircuitBreaker` (`model-primary`, `TaggedCircuitBreakerMetrics`, state-change log) | `@ConditionalOnMissingBean(name = "modelCircuitBreaker")` |
| `ModelFallbackAdvisor` | `@ConditionalOnMissingBean` |
| `AnthropicHttpClientBuilderCustomizer` | Nested configuration, `@ConditionalOnClass(AnthropicHttpClientBuilderCustomizer)`, `@ConditionalOnMissingBean(name = "anthropicEmptyReplyCustomizer")` |

The breaker backs off by name, so a second `CircuitBreaker` an agent keeps for something else does not remove the model's (tested). A `SmartInitializingSingleton`, `agentModelSettingsCheck`, calls `selectedPrices()` on every start, so a missing ID or price fails startup even when the agent replaces `ModelPrices` (code review). The loop adapters read the pinned ID through `ModelOptionsFactory.modelId()`, so their constructors are unchanged.

### Ordering

`AgentTelemetryAutoConfiguration` gains `after = AgentModelAutoConfiguration.class`. Its `RunTelemetry` is `@ConditionalOnBean(ModelPrices)`, and `ModelPrices` now comes from the model auto-configuration. A platform integration test checks that both exist with no `ModelPrices` bean from the test application.

### No back-off when settings are missing

The auto-configuration has no condition on IDs being set. An agent without IDs fails startup naming the property (acceptance criterion 3), instead of silently running without a fallback. The platform's telemetry test applications therefore set IDs and prices too, and stop defining `ModelPrices` themselves.

### Defaults, and what research's `application.yml` keeps

The two defaults post-processors share one loader, `PlatformDefaults.addLast(environment, source, location)`, a small static helper in `com.agentlab.platform.telemetry`.

| Line in research's yml today | After |
| --- | --- |
| `spring.ai.model.chat: ${CHAT_MODEL:anthropic}` | Model defaults |
| `spring.ai.model.{embedding,decision,image,moderation,audio.*}: none` | Model defaults |
| `spring.ai.anthropic.api-key: ${ANTHROPIC_API_KEY:}` | Model defaults |
| `spring.ai.anthropic.max-retries: 0`, `spring.ai.openai.max-retries: 0` | Model defaults (AG-M8) |
| `spring.ai.retry.max-attempts: 0`, `on-http-codes: 429` | Model defaults |
| `spring.ai.tools.resolution.fallback.enabled` | Research (tool setting) |
| `research.model.provider: ${spring.ai.model.chat}` | Model defaults, as `agentlab.model.provider` |
| `research.model.ids`, `fallback-ids`, `prices` | Research, as `agentlab.model.*` |
| `research.model.max-tokens`, `effort`, `retry`, `circuit-breaker` | Model defaults; research keeps no override, because its values equal the defaults. They are also `AgentModelProperties`' own defaults, and a unit test keeps the two equal. They must be in the file because a partial override, such as `retry.delay` alone, binds the record's other fields to zero (found when the research tests first ran) |
| `application-nvidia.yml` | Research, renamed to `agentlab.model.*` |

### Tests

| Test | Kind | What it checks |
| --- | --- | --- |
| `AgentModelPropertiesTest` | unit, moved from `ResearchPropertiesTest` | IDs, prices, messages, retry bounds |
| `ModelErrorsTest` | unit, moved | Statuses and I/O per provider; with a `FilteredClassLoader` hiding `com.openai`, the rules still classify a `RestClient` 503 |
| `AnthropicEmptyReplyInterceptorTest` | unit, moved | Unchanged |
| `AgentModelAutoConfigurationTest` | unit, `ApplicationContextRunner` | Back-off of each bean; starts with the OpenAI SDK filtered out |
| `AgentModelAutoConfigurationIntegrationTest` | integration | A `model-agent` config with only IDs and prices, and the OpenAI starter on the classpath: the platform beans, `RunTelemetry`, `decision: none`, `model-primary` metrics. Shown red without `decision: none` in the defaults |
| `AgentModelStartupIntegrationTest` | integration | A missing price and a missing ID fail startup naming the property; an agent override of `max-tokens` wins |

The research tests keep their assertions; only property names and imports change. Criterion 5 is checked outside the gates: the built image starts healthy in the compose stack under `CHAT_MODEL=anthropic` and under the `nvidia` profile. NVIDIA uses a placeholder key, which proves startup only.

## Risks / Trade-offs

- **The settings are hidden from the agent's yml.** Mitigations: comments in `model-defaults.yml`, the `platform-core` module description, and a line in `platform-core/CONTEXT.md`.
- **A Spring AI starter's own defaults could load above ours.** The defaults are the lowest source, and Spring AI's `@ConditionalOnProperty` reads the environment, so `decision: none` applies. The integration test's red run proves it.
- **#57 is open on the same docs** (README, `CONTEXT.md`, learnings). Whichever merges second merges `main` and reruns the gate.
