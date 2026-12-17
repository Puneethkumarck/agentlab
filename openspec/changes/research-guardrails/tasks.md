# Tasks

## 1. Platform: run, audit, fence

- [x] 1.1 `RunOutcome.GUARD_TRIPPED`; `RunContext.tripGuard()`, `goalTool()` and an `AuditLog`-taking `start` overload that audits a stop once when first set. `RunContextTest` covers trip-then-before-call, a trip not replacing a budget stop, and one audit event after repeated checks
- [x] 1.2 `audit` package: `AuditLog`, `AuditEvent` (`GuardDecision`, `RunStopped`), `Slf4jAuditLog` writing one JSON line to `agentlab.audit`. Its test asserts the JSON fields with a logback `ListAppender`
- [x] 1.3 `guard.Fence.wrap` and `FencingToolCallingManager`. Tests cover escaping `&`, `<` and `>`, a break-out leaving one closing tag, every response of the last tool message fenced, and `returnDirect` kept

## 2. Platform: detectors, guards, masking

- [ ] 2.1 `masking.PiiDetector` and `PiiMasker`. Tests cover each rule matching and its placeholder, and Luhn, mod-97, date, amount, coordinate, revision-ID and UUID non-matches
- [ ] 2.2 `guard.Guard`, `InjectionMarkerGuard`, `PiiGuard`, `Guardrails` (timeout, fail closed, audit, trip) and `GuardAdvisor` (input once on the first call via the `INPUT` parameter, output on text plus goal-tool arguments, empty reply on a trip). Tests run in a scripted advisor chain: refuse, pass, throw, hang past the timeout, input trip makes no model call, output trip runs no tool
- [ ] 2.3 Logging masking (`masking.xml`, masking message and throwable converters), `MaskingObservationFilter` and the masking `MeterFilter`. Tests cover a logged message and an exception message masked through a configured logback context, an observation's key values masked, and a meter tag masked

## 3. Research: wiring

- [ ] 3.1 `ErrorCodes.GUARD_TRIPPED` (`AGL-RES-0010`), the `ResearchMapper` case, an `ERRORS.md` row, and `ResearchRunContext.outcome` preferring a guard trip over a final answer. Unit tests extend `ErrorCodesTest`, `ResearchMapperTest` and the adapter tests
- [ ] 3.2 `ResearchProperties.Guard(timeout)`; `GuardrailsConfiguration` (guards, `Guardrails`, `AuditLog`, observation and meter filters); the bean post-processor builds `Fencing(Repairing(…))`; both adapters pass the question as `GuardAdvisor.INPUT` and attach `GuardAdvisor`; `ResearchRunContext.start` passes the `AuditLog`. Unit tests: properties default, the adapters ending `GUARD_TRIPPED` with no repair call on an output trip
- [ ] 3.3 Prompts system v5 and question v3 (both fences named as data), `ResearchPrompts` using `Fence`, and the `application.yml` bump. Extend the prompt tests
- [ ] 3.4 `ToolErrorProcessor` masks the cause message; `logback-spring.xml`; Spring AI content capture set off in `application.yml`, with a unit test reading the YAML. Extend `ToolErrorProcessorTest`
- [ ] 3.5 Detector false-positive test over the research fixtures' questions, answers and article texts

## 4. Research: business tests (both loops)

- [ ] 4.1 Fixture helper to unwrap a fenced tool result; update the business tests that parse tool results. Run the changed classes
- [ ] 4.2 `GuardrailsBusinessTest`: injection question and email question refused with no model request; answer leaking an email refused; each guard throwing at input and at output refused; audit lines for a refusal and a step-limit stop; an oversized question with an email and key logged masked. Run it and `businessTestHandWrittenLoop` for the class
- [ ] 4.3 `PromptInjectionBusinessTest`: the injected Wikipedia page answered with exact tool calls, no Frankfurter call, no injected text, and the escaped fence in the recorded request; the model echoing the injection is `GUARD_TRIPPED`. Run under both loops

## 5. Docs

- [ ] 5.1 `agents/research/THREAT-MODEL.md` (injection, excessive agency, memory poisoning n/a, data leaks, trifecta), checked against the spec's scenario
