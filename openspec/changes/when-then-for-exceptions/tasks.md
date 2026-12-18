# Tasks

## 1. The check

- [ ] 1.1 Source fixture with a `// when/then` section that asserts no exception, and a test in `TestSourceShapeTest` expecting the violation; add an `assertThatCode` test to the compliant fixture; then extend `TestSourceShape`; verify: `TestSourceShapeTest` passes

## 2. Existing tests

- [ ] 2.1 `AgentArchitectureRulesTest`: inline `assertViolation` / `assertCompliant` into each test under `// given` and `// when/then`, same assertions, helpers deleted; verify: the class passes and platform-test's freeze store loses those entries
- [ ] 2.2 `EvalHarnessArchitectureTest`, `RunPackageArchitectureTest`: `assertThatCode(() -> rule.check(classes)).doesNotThrowAnyException()`; verify: both pass
- [ ] 2.3 `ModelRepliesTest`: split the two tests into `// when` and `// then`; verify: the class passes
- [ ] 2.4 MockMvc tests in `ResearchControllerIntegrationTest`, `HealthIntegrationTest`, `OllamaStartupIntegrationTest`, `NvidiaProviderIntegrationTest`: `var response = mvc.perform(...)` under `// when`, `response.andExpect(...)` under `// then`; verify: those classes run by name and pass

## 3. Gate

- [ ] 3.1 Delete the `check pending: #63` learnings entry; `make fast` passes with a clean tree after it
