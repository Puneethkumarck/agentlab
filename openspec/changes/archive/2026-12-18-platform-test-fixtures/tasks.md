## 1. platform-core fixtures

- [x] 1.1 `ChatClientFixtures` and `ModelFallbackFixtures`; move `GuardAdvisorTest`, `ModelFallbackAdvisorTest`, `RunBudgetAdvisorTest`; verify: the three classes pass
- [x] 1.2 `RunFixtures` run builders; move `RunContextTest`, `AgentGuardrailsAutoConfigurationTest` (plus `GuardFixtures`, `@TestConfiguration`), `GuardrailsTest`, `FencingToolCallingManagerTest`; verify: those classes pass
- [x] 1.3 `TelemetryFixtures`; move `RunTelemetryTest`, `PayloadRecorderTest`, `MeteredAuditLogTest`, `MeteredToolCallingManagerTest`, `ToolCallingChainPostProcessorTest`, `TelemetryDefaultsEnvironmentPostProcessorTest`; verify: those classes pass
- [x] 1.4 Model, tool, masking and audit fixtures; move `ModelErrorsTest`, `AnthropicEmptyReplyInterceptorTest`, `ModelDefaultsEnvironmentPostProcessorTest`, `AgentModelAutoConfigurationTest` (`@TestConfiguration`), `ToolErrorAutoConfigurationTest` (`@TestConfiguration`), `ToolErrorProcessorTest`, `UnknownToolResolverTest`, `MaskingConvertersTest`, `Slf4jAuditLogTest`; verify: those classes pass
- [x] 1.5 `start(...)` of the two startup integration tests into one fixture; verify: both integration classes run by name and pass

## 2. platform-test and platform-eval

- [x] 2.1 `ArchitectureFixtures`, `HttpFixtures`, `FinalAnswerFixtures`; move `AgentArchitectureRulesTest`, `AnthropicStubsTest`, `ReturnDirectFinalAnswerTest`; verify: those classes pass
- [x] 2.2 `EvalCaseFixtures` additions; move `EvalRunnerTest`, `ResultsTableTest`; verify: both pass

## 3. Gate

- [x] 3.1 `make fast` passes twice and leaves a clean tree; the three freeze stores hold only their rule key
