## 1. Platform model package (test first)

- [ ] 1.1 Move `ModelErrorsTest` and `AnthropicEmptyReplyInterceptorTest` to `platform-core`; add the `FilteredClassLoader` case; build: `resilience4j-micrometer`, OpenAI starter compile-only and test
- [ ] 1.2 `ModelErrors` split by provider, and `AnthropicEmptyReplyInterceptor`, in `com.agentlab.platform.model`; tests pass
- [ ] 1.3 `AgentModelPropertiesTest` (from `ResearchPropertiesTest`'s model cases, messages naming `agentlab.model.*`), then `AgentModelProperties`
- [ ] 1.4 `AgentModelAutoConfigurationTest` (`ApplicationContextRunner`): each bean, back-off, start without the OpenAI SDK; then `AgentModelAutoConfiguration`, its imports entry, and telemetry ordered after it
- [ ] 1.5 `model-defaults.yml`, `ModelDefaultsEnvironmentPostProcessor`, the shared loader; a unit test of source order and values
- [ ] 1.6 Integration tests `AgentModelAutoConfigurationIntegrationTest` and `AgentModelStartupIntegrationTest`, with the OpenAI starter on the integration classpath; shown red without `decision: none`; telemetry test configs set IDs and prices, and `TelemetryTestApplication` drops its `ModelPrices` bean

## 2. Research uses the platform

- [ ] 2.1 Delete `ModelResilienceConfiguration`, `ModelErrors`, `AnthropicEmptyReplyInterceptor` and their tests, and `ResearchProperties.Model` and its tests
- [ ] 2.2 `ModelOptionsFactory`, both loop adapters, `ResearchEval` and the test fixtures read `AgentModelProperties`; `WireMockProperties` and assertions move to `agentlab.model.*`
- [ ] 2.3 `application.yml` keeps only IDs, fallback IDs, prices and the tool resolution switch; `application-nvidia.yml` renamed
- [ ] 2.4 Run research's resilience and provider integration tests (`OllamaResilienceIntegrationTest`, `OllamaStartupIntegrationTest`, `NvidiaProviderIntegrationTest`, `NvidiaProfileOnClaudeIntegrationTest`, `DefaultChatModelIntegrationTest`, `HealthIntegrationTest`) and `ModelResilienceBusinessTest`
- [ ] 2.5 Run `make fast`

## 3. Docs and the local stack

- [ ] 3.1 README cost line, the two learnings entries, both upstream reports' workaround sections, `platform-core/CONTEXT.md` and the module description
- [ ] 3.2 Build the image and start the compose stack under `CHAT_MODEL=anthropic` (real key) and under the `nvidia` profile (placeholder key): research reports healthy in both
- [ ] 3.3 Run `make fast`
