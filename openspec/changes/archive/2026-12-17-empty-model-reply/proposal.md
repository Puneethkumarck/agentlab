# Proposal

## Why

Issue #29, found in #11. Spring AI 2.1's `AnthropicChatModel` turns a reply with empty `content` into a `ChatResponse` with no generations. #11 rewrites only an empty refusal below Spring AI. An empty reply with any other stop reason, such as an empty `end_turn` (the Claude docs' "Stop reasons and fallback" page describes it), still reaches both loops with no generation. Their repair of a reply without a final answer then calls `getResult().getOutput()` on `null`, and the question ends as a 500.

## What Changes

- A reply that carries nothing (no generation, or one whose output has no text and no tool call) is treated like a reply that ended without calling `final_answer`: the run gets its one repair, and an empty reply after the repair ends the run as Invalid answer (`AGL-RES-0001`).
- The repair request adds no assistant message for an empty reply, since the Messages API rejects an assistant message with empty content; it carries only the `AGL-RES-0108` reminder.
- This holds under both loops and for any provider, since the fix sits where the loops read the reply. #11's Anthropic interceptor is widened from empty refusals to every empty reply, so the reply's tokens still count against the run budget.
- `AnthropicStubs` gains an empty `end_turn` reply.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `research-api`: an empty reply is repaired like a reply without a final answer.
- `model-test-support`: an empty reply stub.

## Impact

- `platform-core`: `ModelReplies.output(reply)`, the reply's assistant message when it carries text or a tool call.
- `agents/research`: `FinalAnswerReminderAdvisor` and `HandWrittenLoopResearchAdapter` use it in their repair; `AnthropicRefusalInterceptor` becomes `AnthropicEmptyReplyInterceptor`.
- `platform-test`: `AnthropicStubs.emptyReply()`.
- No HTTP contract change: the response is the existing 200 outcomes, never a 500.
