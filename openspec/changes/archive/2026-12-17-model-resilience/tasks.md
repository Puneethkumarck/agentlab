# Tasks

## 1. Run package: refusal and the fallback switch

- [x] 1.1 Add `MODEL_REFUSED` to `RunOutcome`, and `RunContext.afterRefusal(tokens)` (counts step and tokens, stops with `MODEL_REFUSED` unless stopped, audited once) and `switchToFallbackModel()` / `onFallbackModel()`, test-first in `RunContextTest` and `RunOutcomeTest`
- [x] 1.2 Add `ModelReplies.refused(reply)` (finish reason `refusal`, case ignored; null-safe), test-first in `ModelRepliesTest`
- [x] 1.3 Make `RunBudgetAdvisor` call `afterRefusal` for a refused reply and return the stopped reply, test-first in `RunBudgetAdvisorTest`

## 2. Fallback advisor (platform-core)

- [x] 2.1 Write `ModelFallbackAdvisorTest` through the production loop builder (`ChatClient.builder(model, ObservationRegistry.NOOP, null, null, ToolCallingAdvisor…)`) with a scripted model that can throw: transient error retried 3 times then fallback; non-transient error rethrown after one call with no fallback; recovery after one retry; open breaker skips the primary (window of 1); a refusal is not a breaker failure; sticky switch for the run's next call; fallback prompt has the fallback model ID, the same tool callbacks and tool context, and no `ReasoningPart` while text and tool calls stay; both failing throws `ModelUnavailableException` with the run ID
- [x] 2.2 Implement `ModelFallbackAdvisor` and `ModelUnavailableException` until `ModelFallbackAdvisorTest` passes; extend `ScriptedChatModel` in `platform-test` with a scripted failure if the test needs it, with its own test

## 3. Test stubs (platform-test)

- [x] 3.1 Add model-keyed `stubConversation(model, …)` and `stubFailure(model, status)`, and `refusal()` and `withThinking(…)` body builders to `AnthropicStubs`, test-first in `AnthropicStubsTest`

## 4. Research wiring

- [x] 4.1 Add `research.model.fallback-ids`, `research.model.retry.*` and `research.model.circuit-breaker.*` to `ResearchProperties` with `fallbackId()` failing when missing, test-first in `ResearchPropertiesTest`; set them and the provider retry switches (`spring.ai.anthropic.max-retries: 0`, `spring.ai.openai.max-retries: 0`, `spring.ai.retry.max-attempts: 0`, `spring.ai.retry.on-http-codes: 429`) in `application.yml`
- [x] 4.2 Add `ModelErrors.isTransient` for the Anthropic and OpenAI SDK exceptions and `RestClient` errors, test-first in `ModelErrorsTest`
- [x] 4.3 Add the circuit breaker, retry policy and advisor beans and register the advisor as a default advisor on `researchChatClient`; set a 1 ms retry delay for tests in `WireMockProperties` and reset the breaker in `BusinessTest`
- [x] 4.4 Add research `ModelUnavailableException(RunId)` (not an `InternalException`), map the platform exception to it in both adapters, answer it with 503 `AGL-RES-0002` and `details.errors.runId`, and send `ModelServerException` to the generic 500 `AGL-RES-0004` handler; add `MODEL_REFUSED` → `AGL-RES-0011` to `ErrorCodes` and `ResearchMapper`, test-first in `ErrorCodesTest` and `ResearchMapperTest`
- [x] 4.5 Make the hand-written loop record a refused reply with `afterRefusal` before its repair branch, test-first in `HandWrittenLoopResearchAdapterTest`

## 5. Business tests (both loops)

- [x] 5.1 Write `ModelResilienceBusinessTest` (replacing `ModelFailureBusinessTest`): primary 5xx from step 2, thinking block at step 1, fallback answers → 200 `ANSWERED`, 1 + 4 primary requests, fallback requests with model `claude-sonnet-5-5` and no `thinking` block but the `tool_use` and `tool_result`; refusal → 200 `MODEL_REFUSED` `AGL-RES-0011` after one request; both down → 503 `AGL-RES-0002` with a UUID `details.errors.runId`, 4 requests per model; 400 → 500 `AGL-RES-0004` after one request. Run it, then the same class with `-Dresearch.loop=hand-written` through `businessTestHandWrittenLoop --tests`

## 6. Documentation

- [x] 6.1 Update `agents/research/ERRORS.md` (0002 now 503 with run ID, 0004 covers a rejected model request, new 0011) and the platform `CONTEXT.md` run outcome (refused by the model) and add **Fallback model**; run `make fast` and verify it exits 0

## Workflow follow-up

- Archive the change after review (issue-to-pr step 6).
