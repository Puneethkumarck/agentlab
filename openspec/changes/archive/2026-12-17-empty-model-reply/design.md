# Design

## Context

`FinalAnswerReminderAdvisor` (framework loop) and `HandWrittenLoopResearchAdapter` (hand-written loop) both repair a reply that has no tool call and no recorded final answer: they append the reply's assistant message and a user message with the `AGL-RES-0108` reminder, then call the model again. Both read the assistant message as `reply.getResult().getOutput()`, which is `null` when the reply has no generation. Spring AI 2.1's `AnthropicChatModel.internalCall` returns `new ChatResponse(List.of())` for any reply with empty `content` (see `docs/upstream/spring-ai-anthropic-empty-refusal.md`); #11's `AnthropicRefusalInterceptor` fills in only an empty refusal.

## Goals / Non-Goals

**Goals:** an empty reply under either loop and any provider takes the same path as a reply that ended without `final_answer`; no 500.

**Non-Goals:** a new outcome or error code for an empty reply; retrying an empty reply as an outage.

## Decisions

### 1. Handle it where the loops read the reply

`ModelReplies.output(@Nullable ChatResponse)` returns `Optional<AssistantMessage>`: the first generation's output when it has non-blank text or a tool call, otherwise empty. Both repairs append the assistant message only when present, then the reminder. This works for every provider, including one whose client drops the generation altogether.

A reply that holds only a thinking block also counts as carrying nothing, and its message is not sent back: a thinking block alone is no turn the model can continue from, and the main spec's "pass each `AssistantMessage` back unchanged" applies to the turns that carry text or tool calls. `ModelRepliesTest` pins it.

### 1a. Keep the usage of an empty Anthropic reply

#11's interceptor is widened, and renamed `AnthropicEmptyReplyInterceptor`: every 200 JSON Messages API reply with empty `content`, whatever its stop reason, gets one empty text block. Spring AI then keeps a generation with its finish reason and the reply's usage, so `afterModelCall` counts its tokens against the run budget (AG-L1) and the logged usage (AG-L7). The blank assistant message this produces is dropped by `ModelReplies.output`, so it is never sent back. Code review found that without it an empty reply counted 0 tokens, now that the run goes on past it.

### 2. Two user turns in a row are acceptable

Without the empty assistant message, the reminder follows the previous user or tool-result message, so the repair request has two user-role turns in a row. The Messages API combines consecutive turns of the same role into one turn, so the request stays valid; Ollama and OpenAI-compatible chat APIs accept consecutive user messages too.

### 3. Counting

An empty reply is still a model call: `afterModelCall` counts its step and, with decision 1a, its tokens (an empty step, which stagnation does not treat as a repeated tool call). The repair budget is the existing one repair per run.

## Risks / Trade-offs

- [A model that keeps replying empty uses the run's one repair] → Intended: it ends as Invalid answer, the same as a model that keeps replying text without `final_answer`.
