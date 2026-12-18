## 1. Platform model package (test first)

- [x] 1.1 Move `ModelErrorsTest` and `AnthropicEmptyReplyInterceptorTest` to `platform-core`; add the `FilteredClassLoader` case; build: `resilience4j-micrometer`, OpenAI starter compile-only and test
- [x] 1.2 `ModelErrors` split by provider, and `AnthropicEmptyReplyInterceptor`, in `com.agentlab.platform.model`; tests pass
- [x] 1.3 `AgentModelPropertiesTest` (from `ResearchPropertiesTest`'s model cases, messages naming `agentlab.model.*`), then `AgentModelProperties`
- [x] 1.4 `AgentModelAutoConfigurationTest` (`ApplicationContextRunner`): each bean, back-off, start without the OpenAI SDK; then `AgentModelAutoConfiguration`, its imports entry, and telemetry ordered after it
- [x] 1.5 `model-defaults.yml`, `ModelDefaultsEnvironmentPostProcessor`, the shared loader; a unit test of source order and values
- [x] 1.6 Integration tests `AgentModelAutoConfigurationIntegrationTest` and `AgentModelStartupIntegrationTest`, with the OpenAI starter on the integration classpath; shown red without `decision: none`; telemetry test configs set IDs and prices, and `TelemetryTestApplication` drops its `ModelPrices` bean

## 2. Research uses the platform

- [x] 2.1 Delete `ModelResilienceConfiguration`, `ModelErrors`, `AnthropicEmptyReplyInterceptor` and their tests, and `ResearchProperties.Model` and its tests
- [x] 2.2 `ModelOptionsFactory`, both loop adapters, `ResearchEval` and the test fixtures read `AgentModelProperties`; `WireMockProperties` and assertions move to `agentlab.model.*`
- [x] 2.3 `application.yml` keeps only IDs, fallback IDs, prices and the tool resolution switch; `application-nvidia.yml` renamed
- [x] 2.4 Run research's resilience and provider integration tests (`OllamaResilienceIntegrationTest`, `OllamaStartupIntegrationTest`, `NvidiaProviderIntegrationTest`, `NvidiaProfileOnClaudeIntegrationTest`, `DefaultChatModelIntegrationTest`, `HealthIntegrationTest`) and `ModelResilienceBusinessTest`
- [x] 2.5 `retry` and `circuit-breaker` defaults in `model-defaults.yml` too, so a partial override keeps the other fields; unit tests for that and for the file matching the record's defaults
- [x] 2.6 Run `make fast`

## 3. Docs and the local stack

- [x] 3.1 README cost line, the two learnings entries, both upstream reports' workaround sections, `platform-core/CONTEXT.md` and the module description
- [x] 3.2 Build the image and start the compose stack under `CHAT_MODEL=anthropic` (real key) and under the `nvidia` profile (placeholder key): research reports healthy in both
- [x] 3.3 Run `make fast`

## 4. Review fixes

- [x] 4.1 Test first: a missing pinned ID fails startup when the agent brings its own `ModelPrices`; `agentModelSettingsCheck` added
- [x] 4.2 Test: another `CircuitBreaker` of the agent leaves the model's in place; the spec states the by-name back-off
- [x] 4.3 Test tasks drop `CHAT_MODEL`; `// when` markers in the new platform tests
