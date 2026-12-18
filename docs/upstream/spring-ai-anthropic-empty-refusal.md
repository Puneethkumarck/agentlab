# Spring AI 2.1: an Anthropic refusal with empty content reaches the application as an empty response

## Summary

The Claude Messages API answers a refusal with HTTP 200, `"stop_reason": "refusal"` and an empty `content` array. `AnthropicChatModel.call()` in Spring AI 2.1.0 turns any reply with empty content into `new ChatResponse(List.of())`. That response has no generations, no finish reason, no usage and no response metadata. The application therefore cannot tell a refusal from an empty reply. The refused call's tokens are also lost to usage accounting.

## Versions

| Component | Version |
| --- | --- |
| Spring AI (`spring-ai-anthropic`, `spring-ai-autoconfigure-model-anthropic`) | 2.1.0 |
| Anthropic Java SDK (`anthropic-java-core`) | 3.8.0 |
| Spring Boot | 4.2.0 |
| Java | 25 |
| Call path | Blocking `ChatModel.call()` through `ChatClient` (not streaming) |

## What the API sends

From the Claude platform docs, [Refusals and fallback](https://platform.claude.com/docs/en/build-with-claude/refusals-and-fallback), "What a refusal looks like":

```json
{
  "id": "msg_01XFUDYJgAACzvnptvVoYEL",
  "type": "message",
  "role": "assistant",
  "model": "claude-fable-5",
  "content": [],
  "stop_reason": "refusal",
  "stop_details": {
    "type": "refusal",
    "category": "cyber",
    "explanation": "This request was declined because it could enable cyber harm."
  },
  "usage": { "input_tokens": 412, "output_tokens": 0 }
}
```

The docs describe this as "a normal response, not an error". Models that return it include Claude Opus 5.5, Sonnet 5.5, Haiku 5.5 and the Fable models.

## What Spring AI does with it

This was read from the bytecode of `org.springframework.ai.anthropic.AnthropicChatModel` in `spring-ai-anthropic-2.1.0.jar`, method `lambda$internalCall$19`, the body of `internalCall`:

1. It sends the request and parses the SDK `Message`.
2. It reads the rate-limit headers.
3. **If `message.content().isEmpty()`, it logs at debug level and `return new ChatResponse(List.of())`.**
4. Only otherwise does it call `buildGenerations(...)`, which sets each generation's `finishReason` from `message.stopReason()`. It also computes usage, builds `ChatResponseMetadata` through `from(...)` (id, usage, model, rate limit, and the raw message under the `anthropic-response` key), and calls `observationContext.setResponse(...)`.

Step 3 returns before steps 4's work, so for a refusal:

| Expected on the `ChatResponse` | Actual |
| --- | --- |
| One generation with finish reason `refusal` | `getResults()` is empty, and `getResult()` is `null` |
| Usage with `input_tokens` 412 | `EmptyUsage` |
| Metadata id, model, rate limit, `anthropic-response` | Empty metadata |
| Observation context holds the response | `setResponse` is never called |

`buildGenerations` and `finishReasonCategory(...)` already map `StopReason` values. The finish reason would survive if the empty-content branch still built one generation.

## How to reproduce

Point `spring.ai.anthropic.base-url` at a stub, such as WireMock, that answers `POST /v1/messages` with the body above. Then:

```java
ChatResponse reply = chatClient.prompt().user("anything").call().chatResponse();

reply.getResults();                          // []
reply.getResult();                           // null
reply.getMetadata().getUsage();              // EmptyUsage
reply.getMetadata().get("anthropic-response"); // null
```

Any code that then calls `reply.getResult().getOutput()` throws a `NullPointerException`. That includes advisors that inspect the reply.

## Impact

- **A refusal is invisible.** An agent loop cannot end the run as "the model refused". It cannot route the request to another model either, which is what the Anthropic docs recommend for refusals.
- **A refusal looks the same as any other empty reply.** The API can also return an empty `end_turn` (see the docs' "Stop reasons and fallback" page), and both reach the application identically.
- **Token accounting is wrong.** The refused call's input tokens are billed for some refusal categories (the docs' table says "Billed before any output: Yes" for `bio`, `frontier_llm` and `reasoning_extraction`), but they never appear in Spring AI's usage. Budgets and cost tracking built on `ChatResponse` usage undercount.
- **Observability gap.** The chat model observation records no response for these calls.

## Suggested fix

In `internalCall`, when `content` is empty, still return a `ChatResponse` with:

- one `Generation` holding an empty `AssistantMessage`, with `ChatGenerationMetadata` carrying `finishReason(stopReason)` and `finishReasonCategory(...)`
- the metadata from `from(message, usage, …)`, so usage, id, model, rate limit and the raw message are kept
- `observationContext.setResponse(...)` called as for other replies

This also covers an empty `end_turn`, which would then arrive as an empty generation with finish reason `end_turn` instead of no generation at all. The streaming path was not checked.

## Workaround in use

Without replacing the autoconfigured `AnthropicChatModel`, a bean of type `AnthropicHttpClientBuilderCustomizer` adds an OkHttp interceptor through `SpringAiAnthropicHttpClient.Builder.interceptor(...)`. The Anthropic auto-configuration picks the bean up. The interceptor rewrites only a 200 JSON Messages API reply whose `content` is empty, whatever its stop reason, giving it one empty text block. Spring AI then builds a generation whose finish reason is the reply's stop reason (`refusal`, `end_turn`, …), and keeps the usage and metadata. Errors, streams and all other replies pass through untouched. The application then treats a generation with no text and no tool call as an empty reply.

```java
@Bean
AnthropicHttpClientBuilderCustomizer anthropicRefusalCustomizer() {
  return builder -> builder.interceptor(new AnthropicEmptyReplyInterceptor());
}

final class AnthropicEmptyReplyInterceptor implements Interceptor {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String MESSAGE = "message";

  @Override
  public Response intercept(Chain chain) throws IOException {
    var response = chain.proceed(chain.request());
    var type = response.body().contentType();
    if (response.code() != 200 || type == null || !"json".equals(type.subtype())) {
      return response;
    }
    var text = response.body().string();
    return response.newBuilder().body(ResponseBody.create(normalised(text), type)).build();
  }

  private static String normalised(String text) {
    if (!(JSON.readTree(text) instanceof ObjectNode message)
        || !MESSAGE.equals(message.path("type").asString())
        || !(message.get("content") instanceof ArrayNode content)
        || !content.isEmpty()) {
      return text;
    }
    content.addObject().put("type", "text").put("text", "");
    return JSON.writeValueAsString(message);
  }
}
```

The other option considered was wrapping or replacing the `ChatModel` bean. It was rejected because the Anthropic auto-configuration and `ChatClient.Builder` are built around the provider's own `ChatModel` bean.

Since #48 the customizer and interceptor live in `platform-core` (`com.agentlab.platform.model`, bean `anthropicEmptyReplyCustomizer` in `AgentModelAutoConfiguration`), so every agent with the Anthropic starter gets them.

The workaround is tested two ways. Unit tests cover the interceptor (`AnthropicEmptyReplyInterceptorTest`). An end-to-end test stubs the refusal body above over HTTP and asserts that the run ends as refused after exactly one model request.

## Not covered by the workaround

Before #29, an empty reply that was not a refusal, such as an empty `end_turn`, still reached the application as a `ChatResponse` with no generations. Our own loop code then failed on `getResult().getOutput()`. That part was our application's bug, not Spring AI's, and is fixed in #29: both loops now treat a reply with no generation as a reply without a final answer, and send no empty assistant message back. #29 also widened the interceptor (now `AnthropicEmptyReplyInterceptor`) to every empty reply, so the usage of an empty `end_turn` is kept too. The fix suggested above would give it a well-formed empty generation as well.

## Related observation (not a bug)

`ReasoningPart.replayableTo(String)` compares only the payload's provider (`"anthropic"`), not the model. When an application switches from one Claude model to another mid-conversation, Spring AI replays the first model's thinking blocks to the second. The Anthropic API drops blocks the receiving model cannot read, so requests still succeed. An application that wants a clean switch has to strip `ReasoningPart`s itself; a per-model check or a documented hook would help.
