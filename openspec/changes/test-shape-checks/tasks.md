# Tasks

## 1. Rules and their fixtures (platform-test)

- [x] 1.1 Rule fixtures under `platform-test/src/test/java/com/agentlab/fixtures/testshape/` (one package per violation and one compliant package), excluded from JUnit discovery in `platform-test/build.gradle`; verify: `./gradlew :platform-test:compileTestJava`
- [x] 1.2 `TestShapeRulesTest` first, then `TestShapeRules` for rules 1–5 (one violation per method or type for rule 1); verify: the test class passes, each rule fails on its fixture and passes on the compliant one
- [x] 1.3 Freeze behaviour test on a temporary store (new helper fails, removed helper leaves the store); verify: the test passes
- [x] 1.4 `TestSourceShapeTest` first over source fixtures in `src/test/resources/testshape/`, then `TestSourceShape` (rule 6) with the JDK compiler tree API; verify: the test class passes
- [x] 1.5 Import options `TEST_SOURCE_SETS` and `TEST_FIXTURES` with a test like `ProductionClassesTest`; verify: the test passes

## 2. Wiring

- [x] 2.1 Abstract `TestShapeTest` in platform-test main reading the build's system properties; root `build.gradle` makes `test` depend on compiling the other test source sets and passes class dirs, source dirs and the store path as inputs and system properties; verify: `./gradlew :platform-test:compileJava`
- [x] 2.2 One empty `TestShapeTest` subclass in each of `platform-core`, `platform-eval`, `platform-test` and `agents/research`; run them unfrozen on the untouched tree and compare the counts with the issue's audit table; verify: counts written into the pull request notes

## 3. Fix existing violations of rules 2–6

- [x] 3.1 Rule 2: move `@SpringBootTest` of the three client adapter integration tests to an abstract base with the same attributes; verify: run those three classes by name
- [x] 3.2 Rule 3: replace the `any()` matchers in `FinalAnswerReminderAdvisorTest` with real values or `argThat`; verify: the class passes
- [x] 3.3 Rule 4: replace `Thread.sleep` in `GuardrailsTest.HangingGuard` and `EvalRunnerTest` with a latch; verify: both classes pass
- [x] 3.4 Rule 5 violations found by 2.2, if any; verify: the classes pass
- [ ] 3.5 Rule 6: markers in `AgentArchitectureRulesTest` and the other tests, one statement under `// when`, `// when/then` in `NvidiaProviderIntegrationTest`; verify: changed unit test classes pass, changed integration and business test classes run by name

## 4. Freeze and gate

- [ ] 4.1 Create each module's store under `src/test/archunit-store` with rule 1's current violations (store creation forwarded once, then removed); verify: `make fast` passes twice in a row with a clean `git status`
- [ ] 4.2 Add a helper to one `integrationTest` and one `businessTest` class on a warm build; verify: `make fast` fails naming each, then revert
- [ ] 4.3 `make fast` passes
