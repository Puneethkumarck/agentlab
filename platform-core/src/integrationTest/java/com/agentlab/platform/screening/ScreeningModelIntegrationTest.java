package com.agentlab.platform.screening;

import static com.agentlab.platform.stage.StageFixtures.BERTHS;
import static com.agentlab.platform.stage.StageFixtures.INPUT;
import static com.agentlab.platform.stage.StageFixtures.MESSAGES;
import static com.agentlab.platform.stage.StageFixtures.VALID;
import static com.agentlab.platform.stage.StageFixtures.berths;
import static com.agentlab.platform.stage.StageFixtures.runOfSteps;
import static com.agentlab.platform.stage.StageFixtures.screenAndAnswer;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.stage.StageReply;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.trace.data.SpanData;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class ScreeningModelIntegrationTest extends ScreeningIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Test
  void shouldAskTheScreeningModelWithItsOwnLimitAndEffortAndNoSampling() {
    // given
    anthropic.stubConversation(endTurn(VALID));
    var expected =
        JSON.readTree(
            """
            {"model":"claude-haiku-5-5","max_tokens":1024,
             "system":"You list berths.",
             "messages":[{"role":"user","content":"Who is in the harbour?"}],
             "output_config":{"effort":"low","format":{"type":"json_schema","schema":{
               "type":"object",
               "properties":{
                 "ships":{"type":"array","items":{
                   "type":"object",
                   "properties":{
                     "name":{"type":"string"},
                     "cargo":{"type":"string","enum":["GRAIN","TIMBER"]}},
                   "required":["name","cargo"],
                   "additionalProperties":false}},
                 "free":{"type":"integer","format":"int32"},
                 "note":{"type":"string"}},
               "required":["ships","free"],
               "additionalProperties":false}}}}
            """);

    // when
    var reply = screening.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(anthropic.messageRequests()).containsExactly(expected);
  }

  @Test
  void shouldPriceEachCallOfARunAtItsOwnModel() {
    // given
    anthropic.stubConversationFor(PRIMARY, withUsage(endTurn(VALID), 10_000, 1_000));
    anthropic.stubConversationFor(SCREENING, withUsage(endTurn(VALID), 10_000, 1_000));
    var run = runOfSteps(5);

    // when
    screenAndAnswer(run, screening, answering);

    // then
    assertThat(prices.cost(run.calls())).isEqualByComparingTo("0.0615");
  }

  @Test
  void shouldTraceEachCallOfARunUnderItsModelAndStage() {
    // given
    anthropic.stubConversation(endTurn(VALID), endTurn(VALID));

    // when
    screenAndAnswer(runOfSteps(5), screening, answering);

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().startsWith("chat "))
        .extracting(
            SpanData::getName,
            span -> span.getAttributes().get(AttributeKey.stringKey("agentlab.stage")))
        .containsExactly(tuple("chat " + SCREENING, "berths"), tuple("chat " + PRIMARY, "berths"));
  }

  @Test
  void shouldStillScreenInARunThatWasSwitchedToTheFallbackModel() {
    // given
    anthropic.stubFailureFor(PRIMARY, 529);
    anthropic.stubConversationFor(FALLBACK, endTurn(VALID));
    anthropic.stubConversationFor(SCREENING, endTurn(VALID));
    var run = runOfSteps(5);
    answering.call(run, MESSAGES, INPUT, berths());

    // when
    var reply = screening.call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(run.calls()).extracting(ModelCall::model).containsExactly(FALLBACK, SCREENING);
    assertThat(anthropic.messageRequestsFor(SCREENING)).hasSize(1);
  }

  @Test
  void shouldKeepAnOutageOfTheScreeningModelAwayFromTheOtherModels() {
    // given
    anthropic.stubFailureFor(SCREENING, 529);
    var run = runOfSteps(5);

    // when/then
    assertThatThrownBy(() -> screening.call(run, MESSAGES, INPUT, berths()))
        .isInstanceOf(ModelUnavailableException.class)
        .hasMessage("The screening model is unavailable for run " + run.id());
    assertThat(anthropic.messageRequestsFor(SCREENING)).hasSize(4);
    assertThat(anthropic.messageRequests()).hasSize(4);
    assertThat(run.onFallbackModel()).isFalse();
    assertThat(modelCircuitBreaker.getMetrics().getNumberOfFailedCalls()).isZero();
  }

  @Test
  void shouldStillScreenWhileThePrimaryModelsCircuitIsOpen() {
    // given
    anthropic.stubConversationFor(SCREENING, endTurn(VALID));
    modelCircuitBreaker.transitionToOpenState();

    // when
    var reply = screening.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(anthropic.messageRequestsFor(FALLBACK)).isEmpty();
  }
}
