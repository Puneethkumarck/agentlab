## Context

The three platform freeze stores list 64 helper methods and 22 nested types (#52). This change moves each to a fixture without changing what any test asserts.

## Goals / Non-Goals

**Goals:**
- Empty the freeze stores of `platform-core`, `platform-test` and `platform-eval`.
- One fixture for each object that several tests build.

**Non-Goals:**
- No change to the rule, the standards (#64), production code or `agents/research` (#54).

## Decisions

### Where each helper goes

Fixture classes sit in the production package of the code they serve, in the module's `testFixtures`.

**`platform-core`, `advisor.ChatClientFixtures`:**
- **`client(ChatModel)`:** merges `GuardAdvisorTest`, `ModelFallbackAdvisorTest` and `RunBudgetAdvisorTest`.
- **`tool(name, returnDirect, onCall)`:** merges the tool builders of `GuardAdvisorTest` (records names), `RunBudgetAdvisorTest` (records JSON input) and `ModelFallbackAdvisorTest`. `tool(name)` is that builder with no `returnDirect` and no callback.
- **`ask(model, [options,] run, tools, params, advisors…)`:** the `call` of `GuardAdvisorTest`, `RunBudgetAdvisorTest` and, through `askPrimary`, `ModelFallbackAdvisorTest`.

**`platform-core`, `advisor.ModelFallbackFixtures`:**
- **From `ModelFallbackAdvisorTest`:** `fallbackAdvisor(breaker, meters)`, `askPrimary(primary, fallback, run, advisor)`, `transientFailures(n)`, `thinkingToolCall(id)`, `assistantMessages(prompt)`, `RoutingModel` and `TransientFailure`.
- **A test field holds the advisor on the test's circuit breaker.**

**`platform-core`, `advisor.RunBudgetFixtures`:** `SlowModel` and `withUsage`, from `RunBudgetAdvisorTest`.

**`platform-core`, `run.RunFixtures`:**
- **`run()`:** merges `ModelFallbackAdvisorTest` and `AgentGuardrailsAutoConfigurationTest`.
- **`run(budget, clock)`:** from `RunBudgetAdvisorTest`.
- **`run(id, budget, clock, stops)`:** from `RunContextTest`, with `Stopped`.
- **`runWithTwoCalls(id, model, clock)`:** from `RunTelemetryTest`, built on `run(id, clock)`.
- **`run(audit)`:** for `GuardAdvisorTest` and `GuardrailsTest`.

**`platform-core`, `guard.GuardFixtures`:**
- **`FailingGuard` and `HangingGuard`:** from `GuardrailsTest`.
- **`ForbiddenGuard` and `RecordingAuditLog`:** from `AgentGuardrailsAutoConfigurationTest`.
- **`decision(runId, stage, guard, verdict, rule)`:** merges four builders, and `Slf4jAuditLogTest` uses it too:
  - `GuardrailsTest.decision`;
  - `AgentGuardrailsAutoConfigurationTest.passed` and `refused`;
  - `MeteredAuditLogTest.decision`.
- **`guardrails(guards, timeout, audit)`:** from `GuardrailsTest`.

**`platform-core`, `telemetry.ToolCallingFixtures`:**
- **`returning(before, returnDirect, responses…)`:** `FencingToolCallingManagerTest.delegate` built the same manager as the existing `returning(responses…)`, which now calls it.

**`platform-core`, `telemetry.TelemetryFixtures`:**
- **`keyValues(context)`:** merges `RunTelemetryTest` and `PayloadRecorderTest`.
- **`toolCalls(meters, agent, tool, result)`:** merges `MeteredToolCallingManagerTest.count` and `ToolCallingChainPostProcessorTest.count`.
- **`guardTrips(meters, agent, guard, stage, verdict)`.** Tags are arguments, so a test names every tag it reads.
- **From `PayloadRecorderTest`:**
  - `traced`;
  - `chat(run, …)` and `unanswered(run, …)`;
  - `toolCallContext`;
  - `idOf` and `bytesOf`.
- **`Capturing(stopped)`:** an observation handler that collects stopped contexts.

**`platform-core`, `CommonFixtures`:**
- **`agentEnvironment(settings)`:** merges the model and telemetry post-processor tests.
  - Both now drop the system environment.
  - The telemetry test passes its `spring.application.name` in the settings.
- **`start(application, config, args…)`:** merges the two `…StartupIntegrationTest.start` copies.

**`platform-core`, `TestUtils`:**
- **`onlyJson(appender)`:** merges `Slf4jAuditLogTest.onlyEvent` and `RunTelemetryTest.onlySummary`. Both now assert there is exactly one line.
- **`onlyRecord(exporter)`:** from `PayloadRecorderTest`.

**`platform-core`, model, tool and masking fixtures:**
- **`model.ModelFixtures`:** the six exception builders of `ModelErrorsTest`, and `AnthropicEmptyReplyInterceptorTest.chain`.
- **`tool.ToolFixtures`:**
  - `echoTool(name)`: merges `UnknownToolResolverTest.tool` and `ToolErrorAutoConfigurationTest.tool`;
  - `toolError(json)`: `ToolErrorProcessorTest.read`;
  - `MissingException`.
- **`masking.LogFixtures`:** `layout(context, pattern)` and `event(context, …)`.

**`platform-test`:**
- **`architecture.ArchitectureFixtures.classesOf(base)`.**
- **`wiremock.HttpFixtures.postMessage(http, body)`:** merges `post` and `send` of `AnthropicStubsTest`.
- **`model.FinalAnswerFixtures`:** `ANSWER_HOLDER`, `Answer` and `Tools`.

**`platform-eval`, added to `EvalCaseFixtures`:**
- **`reportPassing(…)`.**
- **`timedReport(loop, cost, millis)`:** `ResultsTableTest.report`.
- **`pause(duration)`:** `EvalRunnerTest.sleep`.

### Nested `@Configuration` classes become `@TestConfiguration`
**Choice:** relabel the 11 nested `@Configuration(proxyBeanMethods = false)` classes in the three `…AutoConfigurationTest` classes as `@TestConfiguration(proxyBeanMethods = false)`. They stay nested.

**Why:**
- They are bean sets one test class registers with `withUserConfiguration`.
- `@TestConfiguration` is Spring's annotation for that.
- #52's rule allows it, so they stay readable next to the test.

**Alternative:** top-level classes in `testFixtures`. They would be visible to every test and would separate a test from the beans it reads; that is #64's decision to widen.

### State passes as an argument
A helper that read a test field now takes the field as an argument. Examples are the appender, the exporter, the meter registry, the clock and the list of tools run. 

## Risks / Trade-offs

**Risk: a merged helper differs slightly between its copies.** Examples are `tool` with or without `returnDirect`, and the extra application name in one environment builder.

**Mitigation:**
- The differences become parameters or stay as separate, named fixtures.
- Every moved test class runs by name.
