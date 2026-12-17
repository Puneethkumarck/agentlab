# Proposal

## Why

Issue #11. Today any model failure ends the question with a 500, and a model refusal looks like a reply that forgot its final answer, so the run "repairs" it and ends as an invalid answer. AG-M7 asks for a configured fallback model behind a Resilience4j circuit breaker, with a refusal and an outage on separate, tested paths. AG-M8 asks for at most 3 retries, with backoff, on 429, 5xx and timeouts only, without the SDK's and Spring's retries stacking. Parent spec #1 (stories 24 and 25) asks for an outage past the fallback to return a service-unavailable error with a code and the run ID.

## What Changes

- A shared platform advisor wraps every model call of a run under both loops. It retries a transient failure (429, 5xx, timeout, connection failure) up to 3 times with exponential backoff, and never retries any other error.
- A primary model call that still fails transiently, or that a Resilience4j circuit breaker refuses because it is open, goes to a configured fallback model (`research.model.fallback-ids`, per provider: `claude-sonnet-5-5` for Anthropic, `qwen3:4b` for Ollama). The fallback call gets the same retries. A run that switches stays on the fallback for the rest of the run.
- On the switch, earlier thinking blocks are dropped from the conversation sent to the fallback model; tool calls, tool results and text stay.
- The provider clients' own retries are switched off (`spring.ai.anthropic.max-retries: 0`, `spring.ai.openai.max-retries: 0`, `spring.ai.retry.max-attempts: 1`). The Anthropic SDK also retries 408 and 409, so it cannot be the retry owner under AG-M8.
- A reply with `stop_reason: refusal` ends the run with the new outcome `MODEL_REFUSED`: 200 with code `AGL-RES-0011`, the run ID and no report. The run does not repair it and does not fall back.
- **BREAKING** (HTTP contract): when both models stay unavailable, the response is 503 (was 500) with the base `ApiError` body, code `AGL-RES-0002`, and the run ID in `details.errors.runId`. A non-transient provider failure (a 4xx other than 429, from our own configuration) is a sanitised 500 with `AGL-RES-0004`, with no retry and no fallback.
- `AnthropicStubs` gains model-keyed conversations and failures, a refusal reply and a thinking block, so tests can tell the primary's requests from the fallback's.

## Capabilities

### New Capabilities
- `model-resilience`: retries, circuit breaker, fallback model and the thinking-block drop around every model call of a run, as shared platform behaviour.

### Modified Capabilities
- `research-api`: the `MODEL_REFUSED` outcome and its code; 503 for an outage past the fallback; the per-provider fallback model ID; the error-code list.
- `run-budget`: a refusal recorded on the run as its stop.
- `model-test-support`: stubs keyed on the requested model, failure stubs, refusal and thinking replies.

## Impact

- `platform-core`: a new advisor with its exception for "both models unavailable"; `RunOutcome` gains `MODEL_REFUSED`; `RunContext` records a refusal and the switch to the fallback model; `ModelReplies` recognises a refusal; `RunBudgetAdvisor` stops the run on one.
- `agents/research`: resilience configuration (circuit breaker, retry policy, transient-error classifier, fallback IDs), the advisor on the research `ChatClient`, refusal handling in the hand-written loop, a domain exception for an unavailable model mapped to 503, `ErrorCodes`, `ResearchMapper`, `application.yml`, `ERRORS.md`, and the platform `CONTEXT.md` outcome list.
- `platform-test`: `AnthropicStubs` additions.
- No new dependency: Resilience4j circuit breaker is already in `platform-core`; retries use Spring Framework's `RetryTemplate`.
