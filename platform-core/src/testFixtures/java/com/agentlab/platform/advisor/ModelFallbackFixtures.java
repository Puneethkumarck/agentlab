package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.client;
import static com.agentlab.platform.advisor.ChatClientFixtures.tool;
import static com.agentlab.platform.run.RunFixtures.GOAL;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.core.retry.RetryPolicy;

@NoArgsConstructor(access = PRIVATE)
public final class ModelFallbackFixtures {

  public static final String PRIMARY = "primary-model";
  public static final String FALLBACK = "fallback-model";

  public static ModelFallbackAdvisor fallbackAdvisor(
      CircuitBreaker circuitBreaker, MeterRegistry meters) {
    var transientError = (Predicate<Throwable>) TransientFailure.class::isInstance;
    return new ModelFallbackAdvisor(
        FALLBACK,
        circuitBreaker,
        RetryPolicy.builder()
            .maxRetries(3)
            .delay(Duration.ofMillis(1))
            .predicate(transientError)
            .build(),
        transientError,
        meters);
  }

  public static ChatResponse askPrimary(
      ChatModel primary, ChatModel fallback, RunContext run, ModelFallbackAdvisor advisor) {
    return client(new RoutingModel(primary, fallback))
        .prompt()
        .user("question")
        .options(ToolCallingChatOptions.builder().model(PRIMARY))
        .tools(tool("search"), tool(GOAL))
        .toolContext(Map.of(RunContext.KEY, run))
        .advisors(new RunBudgetAdvisor(), advisor)
        .call()
        .chatResponse();
  }

  public static Turn[] transientFailures(int count) {
    return IntStream.range(0, count)
        .mapToObj(index -> Turn.failure(new TransientFailure()))
        .toArray(Turn[]::new);
  }

  public static ChatResponse thinkingToolCall(String callId) {
    var message =
        AssistantMessage.builder()
            .reasoning(
                new ReasoningPart(
                    "let me think",
                    null,
                    new OpaquePayload("anthropic", "signature", "sig-1"),
                    Map.of()))
            .content("")
            .toolCalls(
                List.of(new ToolCall(callId, "function", "search", "{\"q\":\"" + callId + "\"}")))
            .build();
    return new ChatResponse(List.of(new Generation(message)));
  }

  public static List<AssistantMessage> assistantMessages(Prompt prompt) {
    return prompt.getInstructions().stream()
        .filter(AssistantMessage.class::isInstance)
        .map(AssistantMessage.class::cast)
        .toList();
  }

  public static ChatResponse withUsage(ChatResponse response, int input, int output) {
    return new ChatResponse(
        response.getResults(),
        ChatResponseMetadata.builder().usage(new DefaultUsage(input, output)).build());
  }

  public static final class TransientFailure extends RuntimeException {

    public TransientFailure() {
      super("503 overloaded");
    }
  }

  public record RoutingModel(ChatModel primary, ChatModel fallback) implements ChatModel {

    @Override
    public ChatResponse call(Prompt prompt) {
      var model = prompt.getOptions() == null ? null : prompt.getOptions().getModel();
      return FALLBACK.equals(model) ? fallback.call(prompt) : primary.call(prompt);
    }

    @Override
    public ChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }
  }

  public static final class SlowModel implements ChatModel {

    private final AtomicLong nanos;
    private final ChatResponse reply;

    public SlowModel(AtomicLong nanos, ChatResponse reply) {
      this.nanos = nanos;
      this.reply = reply;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
      nanos.addAndGet(Duration.ofMillis(1_500).toNanos());
      return reply;
    }

    @Override
    public ChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }
  }
}
