# Tasks

## 1. Platform

- [x] 1.1 Add `ModelReplies.output(reply)` (first generation's assistant message when it has non-blank text or a tool call; empty for null, no generation, or an empty output), test-first in `ModelRepliesTest`
- [x] 1.2 Add `AnthropicStubs.emptyReply()`, test-first in `AnthropicStubsTest`

## 2. Research loops

- [x] 2.1 Write the business tests in `EmptyReplyBusinessTest`: empty reply then a `final_answer` with only `notAnswerable` is `NOT_FOUND` with the reminder and no empty assistant message in the second request; two empty replies are `INVALID_ANSWER` `AGL-RES-0001` after 2 requests; run the class under `businessTest` and `businessTestHandWrittenLoop` and see it fail
- [x] 2.2 Use `ModelReplies.output` in `FinalAnswerReminderAdvisor` and `HandWrittenLoopResearchAdapter`, with a unit test for a reply with no generations in `FrameworkLoopResearchAdapterTest` and `HandWrittenLoopResearchAdapterTest`, until both loops pass the business tests

## 3. Review fixes

- [x] 3.0 Widen and rename the interceptor to `AnthropicEmptyReplyInterceptor` (any empty Messages API reply), test-first in `AnthropicEmptyReplyInterceptorTest` and the business test "empty reply counts its tokens"; pin a thinking-only reply as carrying nothing in `ModelRepliesTest`

## 4. Docs

- [x] 4.1 Note in `docs/upstream/spring-ai-anthropic-empty-refusal.md` that the application bug it names is fixed (#29), then run `make fast`
