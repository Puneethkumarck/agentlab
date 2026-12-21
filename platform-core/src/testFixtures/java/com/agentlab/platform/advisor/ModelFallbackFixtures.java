package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.ask;
import static com.agentlab.platform.advisor.ChatClientFixtures.tool;
import static com.agentlab.platform.run.RunFixtures.GOAL;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;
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
  public static final String SCREENING = "screening-model";

  public static ModelFallbackAdvisor fallbackAdvisor(
      CircuitBreaker circuitBreaker, MeterRegistry meters) {
    return new ModelFallbackAdvisor(
        FALLBACK, circuitBreaker, threeRetries(), TransientFailure.class::isInstance, meters);
  }

  public static ScreeningModelAdvisor screeningAdvisor(CircuitBreaker circuitBreaker) {
    return new ScreeningModelAdvisor(
        circuitBreaker, threeRetries(), TransientFailure.class::isInstance);
  }

  public static ChatResponse askScreening(
      ChatModel model, RunContext run, ScreeningModelAdvisor advisor) {
    return ask(
        model,
        ToolCallingChatOptions.builder().model(SCREENING),
        run,
        List.of(),
        Map.of(),
        new RunBudgetAdvisor(),
        advisor);
  }

  private static RetryPolicy threeRetries() {
    return RetryPolicy.builder()
        .maxRetries(3)
        .delay(Duration.ofMillis(1))
        .predicate(TransientFailure.class::isInstance)
        .build();
  }

  public static ChatResponse askPrimary(
      ChatModel primary, ChatModel fallback, RunContext run, ModelFallbackAdvisor advisor) {
    return ask(
        new RoutingModel(primary, fallback),
        ToolCallingChatOptions.builder().model(PRIMARY),
        run,
        List.of(tool("search"), tool(GOAL)),
        Map.of(),
        new RunBudgetAdvisor(),
        advisor);
  }

  public static Turn[] transientFailures(int count) {
    return IntStream.range(0, count)
        .mapToObj(index -> Turn.failure(new TransientFailure()))
        .toArray(Turn[]::new);
  }

  public static Turn[] replyThenTransientFailures(ChatResponse reply, int count) {
    return repliesThenTransientFailures(count, reply);
  }

  public static Turn[] repliesThenTransientFailures(int count, ChatResponse... replies) {
    return Stream.concat(
            Arrays.stream(replies).map(Turn::of), Arrays.stream(transientFailures(count)))
        .toArray(Turn[]::new);
  }

  public static ChatResponse thinkingToolCall(String callId) {
    var message =
        AssistantMessage.builder()
            .reasoning(
                new ReasoningPart(
                    "let me think",
                    null,
                    new OpaquePayload("anthropic", "signature", "sig-" + callId),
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
}
