# Design

## Context

Both loops send every model call through the research `ChatClient`. The framework loop runs inside `ToolCallingAdvisor`; the hand-written loop calls the `ChatClient` once per step with tool-calling auto-registration off. `RunBudgetAdvisor` (order `ToolCallingAdvisor.DEFAULT_ORDER + 10`) counts each reply; the hand-written loop counts replies itself. Today a provider exception is caught in each adapter and becomes `ModelServerException` → 500 `AGL-RES-0002`.

Facts that shape the design, read from the 2.1.0 jars and the Claude platform docs:

- Spring AI's `AnthropicChatModel` has no Spring retry. The Anthropic SDK retries on its own (`DEFAULT_MAX_RETRIES = 2`), on 408, 409, 429 and 5xx and on `X-Should-Retry`. A retried 409 breaks AG-M8, so the SDK cannot own the retries.
- Spring AI replays a `ReasoningPart` to any Anthropic model (`replayableTo("anthropic")` checks the provider, not the model). A same-provider fallback therefore receives the primary's thinking blocks unless we strip them. The docs allow stripping them on a model switch.
- A refusal is HTTP 200 with `"content": []`, `"stop_reason": "refusal"` and `stop_details`. Spring AI keeps the raw stop reason as the generation's finish reason, but only when there is a generation: `AnthropicChatModel.internalCall` returns `new ChatResponse(List.of())` for a reply with empty content, which drops the stop reason, usage and metadata.

## Goals / Non-Goals

**Goals:** one mechanism for both loops; one retry owner; a breaker whose state is shared by all runs of the service; refusal as a run outcome.

**Non-Goals:** fallback on refusal (the docs' server-side `fallbacks` beta is not used); fallback and breaker metrics (spec #1 story 54, a later observability issue); a third model; a `Retry-After` header.

## Decisions

### 1. One platform advisor, innermost in the chain

`ModelFallbackAdvisor` in `platform-core`'s `advisor` package, order `ToolCallingAdvisor.DEFAULT_ORDER + 20`, so it runs inside `RunBudgetAdvisor` and the guard: a failed primary plus a fallback reply counts as one step, and only the reply that comes back is guarded. It is registered as a default advisor on the research `ChatClient` bean, so both loops get it with no change to either loop's call. Alternative: a `ChatModel` decorator. Rejected because the Anthropic auto-configuration and the `ChatClient.Builder` are built around the provider's own `ChatModel` bean, and replacing it means fighting conditional beans.

The advisor takes a fallback model ID, a Resilience4j `CircuitBreaker`, a Spring `RetryPolicy` and a `Predicate<Throwable>` that says whether an error is transient. It knows no provider SDK: the agent supplies the classifier. A call with no `RunContext` in its tool context is still retried and falls back, but cannot be sticky.

Flow of one call:

1. If the run is already on the fallback model, go to step 4.
2. Ask the breaker for permission. Refused (open): go to step 4.
3. Call the primary through the retry template, retrying only transient errors. Success: record success, return. A transient error after retries: record it on the breaker, go to step 4. A non-transient error: release the permission without recording, rethrow unchanged.
4. Mark the run as on the fallback model. Rebuild the prompt: options via `mutate().model(fallbackId)` (keeps tool callbacks, tool context, max tokens and effort), and every `AssistantMessage` rebuilt without its `ReasoningPart`s. Call through the same retry template. A transient error after retries: throw `ModelUnavailableException` (platform) carrying the run ID when known and the last error as cause. A non-transient error: rethrow unchanged.

### 2. Retries: Spring Framework `RetryTemplate`, provider retries off

`RetryPolicy.builder().maxRetries(3).delay(…).multiplier(2).maxDelay(…).predicate(transient)` from properties `research.model.retry.{max-retries,delay,multiplier,max-delay}` (defaults 3, 500 ms, 2, 5 s). Business tests set a 1 ms delay. Provider retries off in `application.yml`: `spring.ai.anthropic.max-retries: 0`, `spring.ai.openai.max-retries: 0`, `spring.ai.retry.max-attempts: 0` (Spring AI passes it to `RetryPolicy.maxRetries`, so it counts retries, not attempts) and `spring.ai.retry.on-http-codes: 429`, so Spring AI's Ollama error handler marks it transient. Alternative: Resilience4j Retry. Rejected because it adds a dependency for what Spring core already offers, and the breaker is the only part AG-M7 asks to be Resilience4j.

Transient classifier (`ModelErrors` in research `infrastructure.config`): Anthropic `AnthropicServiceException` with status 429 or ≥ 500 (a 408 is a 4xx, which AG-M8 never retries; a client-side timeout arrives as an I/O exception), and `AnthropicIoException`; the OpenAI SDK's equivalents; `RestClientResponseException` with those statuses, `ResourceAccessException`, and Spring AI's `TransientAiException`, which Spring AI's `ResponseErrorHandler` throws for an Ollama 5xx or a status in `on-http-codes` (an Ollama 4xx is `NonTransientAiException`, which the adapters map to `AGL-RES-0004`). It can name SDK types because research owns them.

### 3. Breaker: one bean, shared by all runs

`CircuitBreaker.of("model-primary", config)` from `research.model.circuit-breaker.{failure-rate-threshold,sliding-window-size,minimum-number-of-calls,wait-duration-in-open-state}` (defaults 50 %, 10, 5, 30 s). Only transient errors are recorded. `BusinessTest` resets it before each test, so failures do not bleed across test classes in the cached context. The open-breaker path is unit-tested with a window of 1, since the business tests never open it.

### 4. Sticky switch lives on `RunContext`

`RunContext.switchToFallbackModel()` and `onFallbackModel()`. The run context already holds per-run state reached through the tool context by every advisor, and the hand-written loop passes the same object. Sticky avoids sending the fallback's thinking blocks back to the primary.

### 5. Refusal is a stop on the run

An OkHttp interceptor in research (`AnthropicRefusalInterceptor`, registered through an `AnthropicHttpClientBuilderCustomizer` bean, which the Anthropic auto-configuration applies) rewrites a 200 JSON reply whose `stop_reason` is `refusal` and whose `content` is empty to carry one empty text block. Spring AI then keeps a generation with finish reason `refusal` and the reply's usage. Other replies, errors and streams pass through unchanged. Alternatives rejected: reading the stop reason from response metadata (Spring AI drops it on this path), and replacing the autoconfigured `ChatModel` (decision 1).

`ModelReplies.refused(reply)` is true when a generation's finish reason equals `refusal`, case ignored. `RunContext.afterRefusal(tokens)` counts the step and tokens and stops with `MODEL_REFUSED` unless a stop is set, so the refusal wins over a budget stop the same reply would trigger, and it is audited like every stop. `RunBudgetAdvisor` calls it instead of `afterModelCall` for a refused reply; the hand-written loop does the same. Because the stop is set before the reply reaches `FinalAnswerReminderAdvisor` (outer, order + 1) or the hand-written loop's repair branch, neither repairs it. `ResearchRunContext.outcome` is unchanged: a guard trip wins, then a recorded final answer, then the stop.

### 6. Errors

- Platform `ModelUnavailableException` (in `advisor`, unchecked, with an optional `RunId`) → each adapter maps it to research `domain.exceptions.ModelUnavailableException(RunId)`, which extends `RuntimeException`, not `InternalException` (vendor failures are not internal, per the architecture standard). The handler answers 503, `AGL-RES-0002`, message "The model is unavailable; retry later", `details.errors = {"runId": ["<uuid>"]}`. The `ApiError` shape is unchanged: the run ID rides in the existing `errors` map rather than a new field.
- A non-transient provider error still becomes `ModelServerException` (an `InternalException`) and now goes through the generic internal handler: 500, `AGL-RES-0004`. Its dedicated handler is removed.
- `AGL-RES-0011` is `MODEL_REFUSED` in `ErrorCodes` and `ResearchMapper`.

### 7. Fallback IDs per provider

`research.model.fallback-ids` mirrors `research.model.ids`. `ResearchProperties.Model.fallbackId()` throws at startup like `pinnedId()`. Anthropic: `claude-sonnet-5-5`, which accepts effort and `tool_choice` `auto` (spec #1 left the ID open). Ollama: `qwen3:4b`.

### 8. Test stubs

`AnthropicStubs.stubConversationFor(model, bodies…)` uses one WireMock scenario per model and matches `$.model`; `stubFailureFor(model, status)` matches the model and never advances a scenario; `refusal()` and `withThinking(reply, thinking, signature)` build bodies. The existing unkeyed methods stay.

## Risks / Trade-offs

- [The backoff lengthens a run past its timeout] → The timeout is checked before each model call, as now; with defaults the worst case for one call is about 2 × (0.5 + 1 + 2) s plus request time, inside the 120 s budget.
- [A fallback model with different tools or effort support] → Spec scenario checks the fallback request shape; Sonnet 5.5 accepts both.
- [A breaker opened by a burst blocks the primary for 30 s] → Acceptable: the fallback answers meanwhile, and the half-open state probes the primary.
- [Stripping thinking loses context the fallback might use] → The fallback model cannot read the primary's blocks anyway (docs); stripping saves tokens.
- [An empty `end_turn` reply that is not a refusal still reaches the loops as a reply with no generations] → Out of scope here; it predates this change and is recorded as a learning.
- [Changing 500 to 503 for `AGL-RES-0002`] → No client depends on it yet; `ERRORS.md` documents the new status.
