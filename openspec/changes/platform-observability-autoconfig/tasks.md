# Tasks

## 1. Platform auto-configuration

- [ ] 1.1 Add `ToolCallingManagerDecorator` and the tool-calling chain builder in `platform-core` test-first: a unit test shows metering outermost, fencing next and agent decorators innermost in `@Order` order, with a rejected result counted as an error and an already-metered manager left alone
- [ ] 1.2 Add `telemetry-defaults.yml` and `TelemetryDefaultsEnvironmentPostProcessor` (registered in `META-INF/spring.factories`), with a unit test that the defaults are the lowest-precedence source and an existing value wins
- [ ] 1.3 Add `AgentTelemetryAutoConfiguration` (registered in `AutoConfiguration.imports`) with the beans and conditions in design.md, and the agent name from `spring.application.name` (fails when blank); verify by compiling and by task 1.5's tests
- [ ] 1.4 Set up `platform-core`'s integration suite (test-scoped actuator, OpenTelemetry starter, OTLP exporters, micrometer OTLP registry) and `TelemetryTestApplication`; verify it compiles
- [ ] 1.5 Move `TelemetryExportIntegrationTest` and `TelemetryExportEnabledIntegrationTest` to `platform-core`, and add `AgentTelemetryAutoConfigurationIntegrationTest` (sampling 1.0, the `agent` tag, content capture off, an agent bean backs off the platform's, an agent setting overrides a default, a missing application name fails startup); verify they pass in one integration-test call

## 2. Research uses the platform

- [ ] 2.1 Delete research's `TelemetryConfiguration`, the audit-log and masking beans from `GuardrailsConfiguration`, and reduce `ToolCallingConfiguration` to one `ToolCallingManagerDecorator` bean for `RepairingToolCallingManager`; verify research compiles and its unit tests pass
- [ ] 2.2 Remove the sampling, OTLP export, metric-tag and content-capture settings from research's `application.yml`, and turn `ObservationContentConfigurationTest` into an integration test of the resolved `Environment` (content capture off, sampling 1.0, tag `agent=research`); verify that test and `RunObservabilityBusinessTest` pass
- [ ] 2.3 Note in `platform-core/CONTEXT.md` or the module's description that depending on `platform-core` brings the observability wiring and defaults; verify `make fast` passes
- [ ] 2.4 Build the research image and start it in the local stack with only the selected provider's key, and check it reports healthy (no model call); record the result in the pull request
