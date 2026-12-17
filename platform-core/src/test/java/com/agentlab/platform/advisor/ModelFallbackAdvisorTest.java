package com.agentlab.platform.advisor;

import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.test.model.ScriptedChatModel.Turn;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.test.model.ScriptedChatModel;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.core.retry.RetryPolicy;

class ModelFallbackAdvisorTest {

  private static final String PRIMARY = "primary-model";
  private static final String FALLBACK = "fallback-model";
  private static final int ATTEMPTS = 4;

  private final CircuitBreaker breaker =
      CircuitBreaker.of(
          "test",
          CircuitBreakerConfig.custom()
              .slidingWindowSize(10)
              .minimumNumberOfCalls(10)
              .recordException(TransientFailure.class::isInstance)
              .build());

  @Test
  void shouldRetryTransientFailureThreeTimesThenAnswerFromFallback() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("from fallback"));
    var run = run();

    // when
    var reply = call(primary, fallback, run);

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("from fallback");
    assertThat(primary.prompts()).hasSize(ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(1);
    assertThat(run.onFallbackModel()).isTrue();
    assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
  }

  @Test
  void shouldRecordEachCallWithTheModelThatServedIt() {
    // given
    var primary =
        ScriptedChatModel.scripted(
            Turn.of(toolCall("c1", "search", "{}")),
            Turn.failure(new TransientFailure()),
            Turn.failure(new TransientFailure()),
            Turn.failure(new TransientFailure()),
            Turn.failure(new TransientFailure()));
    var fallback = ScriptedChatModel.replying(text("from fallback"));
    var run = run();

    // when
    call(primary, fallback, run);

    // then
    assertThat(run.calls()).extracting(ModelCall::model).containsExactly(PRIMARY, FALLBACK);
  }

  @Test
  void shouldCountEachCallSentToFallbackModel() {
    // given
    var meters = new SimpleMeterRegistry();
    var advisor = advisor(breaker, meters);
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("from fallback"));

    // when
    call(primary, fallback, run(), advisor);

    // then
    assertThat(meters.counter("agentlab.model.fallbacks", "model", FALLBACK).count()).isEqualTo(1);
  }

  @Test
  void shouldUsePrimaryReplyAfterOneRetry() {
    // given
    var primary =
        ScriptedChatModel.scripted(
            Turn.failure(new TransientFailure()), Turn.of(text("from primary")));
    var fallback = ScriptedChatModel.replying();
    var run = run();

    // when
    var reply = call(primary, fallback, run);

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("from primary");
    assertThat(primary.prompts()).hasSize(2);
    assertThat(fallback.prompts()).isEmpty();
    assertThat(run.onFallbackModel()).isFalse();
  }

  @Test
  void shouldRethrowNonTransientFailureWithoutRetryOrFallback() {
    // given
    var failure = new IllegalArgumentException("400 bad request");
    var primary = ScriptedChatModel.scripted(Turn.failure(failure));
    var fallback = ScriptedChatModel.replying();

    // when/then
    assertThatThrownBy(() -> call(primary, fallback, run())).isSameAs(failure);
    assertThat(primary.prompts()).hasSize(1);
    assertThat(fallback.prompts()).isEmpty();
    assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
  }

  @Test
  void shouldNotCountRefusalAsBreakerFailureNorFallBack() {
    // given
    var primary = ScriptedChatModel.replying(ScriptedChatModel.refusal());
    var fallback = ScriptedChatModel.replying();

    // when
    call(primary, fallback, run());

    // then
    assertThat(primary.prompts()).hasSize(1);
    assertThat(fallback.prompts()).isEmpty();
    assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
    assertThat(breaker.getMetrics().getNumberOfSuccessfulCalls()).isEqualTo(1);
  }

  @Test
  void shouldSkipPrimaryWhileBreakerIsOpen() {
    // given
    var openingBreaker =
        CircuitBreaker.of(
            "opening",
            CircuitBreakerConfig.custom()
                .slidingWindowSize(1)
                .minimumNumberOfCalls(1)
                .failureRateThreshold(100)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .recordException(TransientFailure.class::isInstance)
                .build());
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("first"), text("second"));
    var advisor = advisor(openingBreaker);
    call(primary, fallback, run(), advisor);

    // when
    var reply = call(primary, fallback, run(), advisor);

    // then
    assertThat(openingBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("second");
    assertThat(primary.prompts()).hasSize(ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(2);
  }

  @Test
  void shouldKeepSwitchedRunOnFallbackForItsNextCalls() {
    // given
    var turns = new ArrayList<Turn>();
    turns.add(Turn.of(toolCall("c1", "search", "{\"q\":\"a\"}")));
    turns.addAll(List.of(transientFailures(ATTEMPTS)));
    var primary = ScriptedChatModel.scripted(turns.toArray(Turn[]::new));
    var fallback =
        ScriptedChatModel.replying(toolCall("c2", "search", "{\"q\":\"b\"}"), text("done"));

    // when
    var reply = call(primary, fallback, run());

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("done");
    assertThat(primary.prompts()).hasSize(1 + ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(2);
  }

  @Test
  void shouldSendFallbackSameToolsAndContextWithoutThinking() {
    // given
    var turns = new ArrayList<Turn>();
    turns.add(Turn.of(thinkingToolCall("c1")));
    turns.addAll(List.of(transientFailures(ATTEMPTS)));
    var primary = ScriptedChatModel.scripted(turns.toArray(Turn[]::new));
    var fallback = ScriptedChatModel.replying(text("done"));
    var run = run();

    // when
    call(primary, fallback, run);

    // then
    var prompt = fallback.prompts().getFirst();
    var options = (ToolCallingChatOptions) prompt.getOptions();
    assertThat(options.getModel()).isEqualTo(FALLBACK);
    assertThat(options.getToolCallbacks())
        .extracting(callback -> callback.getToolDefinition().name())
        .containsExactly("search", GOAL);
    assertThat(options.getToolContext()).containsEntry(RunContext.KEY, run);
    var assistant = assistantMessages(prompt);
    assertThat(assistant).hasSize(1);
    assertThat(assistant.getFirst().getReasoning()).isEmpty();
    assertThat(assistant.getFirst().getToolCalls())
        .containsExactly(new ToolCall("c1", "function", "search", "{\"q\":\"c1\"}"));
    assertThat(prompt.getInstructions()).hasAtLeastOneElementOfType(ToolResponseMessage.class);
    assertThat(assistantMessages(primary.prompts().get(1)).getFirst().getReasoning()).hasSize(1);
  }

  @Test
  void shouldKeepFallbackThinkingOnLaterCallsOfSwitchedRun() {
    // given
    var turns = new ArrayList<Turn>();
    turns.add(Turn.of(thinkingToolCall("c1")));
    turns.addAll(List.of(transientFailures(ATTEMPTS)));
    var primary = ScriptedChatModel.scripted(turns.toArray(Turn[]::new));
    var fallback = ScriptedChatModel.replying(thinkingToolCall("c2"), text("done"));

    // when
    call(primary, fallback, run());

    // then
    var assistant = assistantMessages(fallback.prompts().get(1));
    assertThat(assistant).hasSize(2);
    assertThat(assistant.get(0).getReasoning()).isEmpty();
    assertThat(assistant.get(1).getReasoning()).hasSize(1);
  }

  @Test
  void shouldFailWithModelUnavailableWhenFallbackFailsToo() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var run = run();

    // when/then
    assertThatThrownBy(() -> call(primary, fallback, run))
        .isInstanceOfSatisfying(
            ModelUnavailableException.class,
            exception -> assertThat(exception.runId()).contains(run.id()))
        .hasCauseInstanceOf(TransientFailure.class);
    assertThat(primary.prompts()).hasSize(ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(ATTEMPTS);
  }

  @Test
  void shouldFallBackForCallWithoutRunContext() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("from fallback"));

    // when
    var reply =
        client(new RoutingModel(primary, fallback))
            .prompt()
            .user("question")
            .options(ToolCallingChatOptions.builder().model(PRIMARY))
            .advisors(advisor(breaker))
            .call()
            .chatResponse();

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("from fallback");
  }

  private ModelFallbackAdvisor advisor(CircuitBreaker circuitBreaker) {
    return advisor(circuitBreaker, new SimpleMeterRegistry());
  }

  private ModelFallbackAdvisor advisor(
      CircuitBreaker circuitBreaker, io.micrometer.core.instrument.MeterRegistry meters) {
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

  private ChatResponse call(ChatModel primary, ChatModel fallback, RunContext run) {
    return call(primary, fallback, run, advisor(breaker));
  }

  private ChatResponse call(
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

  private static ChatClient client(ChatModel model) {
    return ChatClient.builder(
            model,
            ObservationRegistry.NOOP,
            null,
            null,
            ToolCallingAdvisor.builder().toolCallingManager(ToolCallingManager.builder().build()))
        .build();
  }

  private static RunContext run() {
    return RunContext.start(RunId.random(), RunBudget.defaults(), GOAL);
  }

  private static ToolCallback tool(String name) {
    return FunctionToolCallback.<Map<String, Object>, String>builder(name, (input, context) -> "ok")
        .inputType(Map.class)
        .build();
  }

  private static Turn[] transientFailures(int count) {
    return IntStream.range(0, count)
        .mapToObj(index -> Turn.failure(new TransientFailure()))
        .toArray(Turn[]::new);
  }

  private static ChatResponse thinkingToolCall(String callId) {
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

  private static List<AssistantMessage> assistantMessages(Prompt prompt) {
    return prompt.getInstructions().stream()
        .filter(AssistantMessage.class::isInstance)
        .map(AssistantMessage.class::cast)
        .toList();
  }

  private static final class TransientFailure extends RuntimeException {

    TransientFailure() {
      super("503 overloaded");
    }
  }

  private record RoutingModel(ChatModel primary, ChatModel fallback) implements ChatModel {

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
