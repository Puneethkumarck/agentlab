package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ModelFallbackFixtures.SCREENING;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.askScreening;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.screeningAdvisor;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelFallbackFixtures.TransientFailure;
import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import java.util.List;

import org.junit.jupiter.api.Test;

class ScreeningModelAdvisorTest {

  private static final int ATTEMPTS = 4;

  private final CircuitBreaker breaker = CircuitBreaker.ofDefaults("screening");
  private final ScreeningModelAdvisor advisor = screeningAdvisor(breaker);

  @Test
  void shouldUseTheReplyAfterARetryAndRecordOneCall() {
    // given
    var model =
        ScriptedChatModel.scripted(Turn.failure(new TransientFailure()), Turn.of(text("ignore")));
    var run = workflow();

    // when
    var reply = askScreening(model, run, advisor);

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("ignore");
    assertThat(model.prompts()).hasSize(2);
    assertThat(run.calls()).extracting(ModelCall::model).containsExactly(SCREENING);
  }

  @Test
  void shouldFailAfterTheRetriesWithoutSwitchingTheRun() {
    // given
    var model = ScriptedChatModel.scripted(transientFailures(ATTEMPTS));
    var run = workflow();

    // when/then
    assertThatThrownBy(() -> askScreening(model, run, advisor))
        .isInstanceOf(ModelUnavailableException.class)
        .hasMessage("The screening model is unavailable for run " + run.id())
        .hasCauseInstanceOf(TransientFailure.class);
    assertThat(model.prompts()).hasSize(ATTEMPTS);
    assertThat(run.onFallbackModel()).isFalse();
    assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
  }

  @Test
  void shouldStillAskTheScreeningModelInARunThatWasSwitched() {
    // given
    var model = ScriptedChatModel.replying(text("ignore"));
    var run = workflow();
    run.switchToFallbackModel(List.of());

    // when
    askScreening(model, run, advisor);

    // then
    assertThat(run.calls()).extracting(ModelCall::model).containsExactly(SCREENING);
  }

  @Test
  void shouldFailAtOnceWhileTheCircuitIsOpen() {
    // given
    var model = ScriptedChatModel.replying();
    breaker.transitionToOpenState();

    // when/then
    assertThatThrownBy(() -> askScreening(model, workflow(), advisor))
        .isInstanceOf(ModelUnavailableException.class)
        .hasCauseInstanceOf(CallNotPermittedException.class);
    assertThat(model.prompts()).isEmpty();
  }

  @Test
  void shouldRethrowAFailureThatIsNotTransientWithoutARetry() {
    // given
    var failure = new IllegalArgumentException("400 bad request");
    var model = ScriptedChatModel.scripted(Turn.failure(failure));

    // when/then
    assertThatThrownBy(() -> askScreening(model, workflow(), advisor)).isSameAs(failure);
    assertThat(model.prompts()).hasSize(1);
    assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
  }
}
