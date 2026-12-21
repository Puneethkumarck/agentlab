package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.client;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.FALLBACK;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.PRIMARY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.askPrimary;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.assistantMessages;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.fallbackAdvisor;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.thinkingToolCall;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.test.model.ScriptedChatModel.Turn;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.advisor.ModelFallbackFixtures.TransientFailure;
import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.test.model.ScriptedChatModel;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class ModelFallbackAdvisorTest {

  private static final int ATTEMPTS = 4;

  private final CircuitBreaker breaker =
      CircuitBreaker.of(
          "test",
          CircuitBreakerConfig.custom()
              .slidingWindowSize(10)
              .minimumNumberOfCalls(10)
              .recordException(TransientFailure.class::isInstance)
              .build());
  private final ModelFallbackAdvisor breakerAdvisor =
      fallbackAdvisor(breaker, new SimpleMeterRegistry());

  @Test
  void shouldRetryTransientFailureThreeTimesThenAnswerFromFallback() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("from fallback"));
    var run = run();

    // when
    var reply = askPrimary(primary, fallback, run, breakerAdvisor);

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("from fallback");
    assertThat(primary.prompts()).hasSize(ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(1);
    assertThat(run.onFallbackModel()).isTrue();
    assertThat(run.usage().steps()).isEqualTo(1);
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
    askPrimary(primary, fallback, run, breakerAdvisor);

    // then
    assertThat(run.calls()).extracting(ModelCall::model).containsExactly(PRIMARY, FALLBACK);
  }

  @Test
  void shouldCountEachCallSentToFallbackModel() {
    // given
    var meters = new SimpleMeterRegistry();
    var advisor = fallbackAdvisor(breaker, meters);
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("from fallback"));

    // when
    askPrimary(primary, fallback, run(), advisor);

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
    var reply = askPrimary(primary, fallback, run, breakerAdvisor);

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
    assertThatThrownBy(() -> askPrimary(primary, fallback, run(), breakerAdvisor))
        .isSameAs(failure);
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
    askPrimary(primary, fallback, run(), breakerAdvisor);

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
    var advisor = fallbackAdvisor(openingBreaker, new SimpleMeterRegistry());
    askPrimary(primary, fallback, run(), advisor);

    // when
    var reply = askPrimary(primary, fallback, run(), advisor);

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
    var reply = askPrimary(primary, fallback, run(), breakerAdvisor);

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
    askPrimary(primary, fallback, run, breakerAdvisor);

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
    askPrimary(primary, fallback, run(), breakerAdvisor);

    // then
    var assistant = assistantMessages(fallback.prompts().get(1));
    assertThat(assistant).hasSize(2);
    assertThat(assistant.get(0).getReasoning()).isEmpty();
    assertThat(assistant.get(1).getReasoning()).hasSize(1);
  }

  @Test
  void shouldDropThePrimarysThinkingFromACallBesideTheOneThatSwitchedTheRun() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.replying(text("first"), text("second"));
    var client = client(new RoutingModel(primary, fallback));
    var options =
        ToolCallingChatOptions.builder()
            .model(PRIMARY)
            .toolContext(Map.of(RunContext.KEY, run()))
            .build();
    var system = new SystemMessage("shared rules");
    var invalid = thinkingToolCall("c1").getResult().getOutput();
    client
        .prompt(new Prompt(List.of(system, new UserMessage("item 1")), options))
        .advisors(breakerAdvisor)
        .call()
        .chatResponse();

    // when
    client
        .prompt(
            new Prompt(
                List.of(system, new UserMessage("item 2"), invalid, new UserMessage("repair that")),
                options))
        .advisors(breakerAdvisor)
        .call()
        .chatResponse();

    // then
    assertThat(invalid.getReasoning()).hasSize(1);
    assertThat(assistantMessages(fallback.prompts().get(1)))
        .singleElement()
        .satisfies(reply -> assertThat(reply.getReasoning()).isEmpty());
  }

  @Test
  void shouldFailWithModelUnavailableWhenFallbackFailsToo() {
    // given
    var primary = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var fallback = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var run = run();

    // when/then
    assertThatThrownBy(() -> askPrimary(primary, fallback, run, breakerAdvisor))
        .isInstanceOfSatisfying(
            ModelUnavailableException.class,
            exception -> assertThat(exception.runId()).contains(run.id()))
        .hasCauseInstanceOf(TransientFailure.class);
    assertThat(primary.prompts()).hasSize(ATTEMPTS);
    assertThat(fallback.prompts()).hasSize(ATTEMPTS);
    assertThat(run.usage().steps()).isEqualTo(1);
    assertThat(run.usage().tokens()).isZero();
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
            .advisors(breakerAdvisor)
            .call()
            .chatResponse();

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("from fallback");
  }
}
