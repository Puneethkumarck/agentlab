package com.agentlab.platform.stage;

import static com.agentlab.platform.stage.StageFixtures.BERTHS;
import static com.agentlab.platform.stage.StageFixtures.INPUT;
import static com.agentlab.platform.stage.StageFixtures.MESSAGES;
import static com.agentlab.platform.stage.StageFixtures.MISSING_FREE;
import static com.agentlab.platform.stage.StageFixtures.VALID;
import static com.agentlab.platform.stage.StageFixtures.WITHOUT_FREE;
import static com.agentlab.platform.stage.StageFixtures.berths;
import static com.agentlab.platform.stage.StageFixtures.callAtOnce;
import static com.agentlab.platform.stage.StageFixtures.free;
import static com.agentlab.platform.stage.StageFixtures.recordingOfBerths;
import static com.agentlab.platform.stage.StageFixtures.runOfSteps;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.cutOff;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.emptyReply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.RunOutcome;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

class StageCallerIntegrationTest extends StageIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Test
  void shouldAskForTheSchemaWithoutToolsToolChoiceOrSampling() {
    // given
    anthropic.stubConversation(endTurn(VALID));
    var expected =
        JSON.readTree(
            """
            {"model":"claude-opus-5-5","max_tokens":8192,
             "system":"You list berths.",
             "messages":[{"role":"user","content":"Who is in the harbour?"}],
             "output_config":{"effort":"medium","format":{"type":"json_schema","schema":{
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
    var reply = stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(anthropic.messageRequests()).containsExactly(expected);
  }

  @Test
  void shouldRepairWithTheModelsReplyUnchangedAndTheProblem() {
    // given
    anthropic.stubConversation(
        withThinking(endTurn(WITHOUT_FREE), "let me look", "sig-1"), endTurn(VALID));
    var run = runOfSteps(5);

    // when
    var reply = stages.call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(run.usage().steps()).isEqualTo(2);
    assertThat(run.usage().tokens()).isEqualTo(240);
    var first = anthropic.messageRequests().getFirst();
    var repair = anthropic.messageRequests().getLast();
    assertThat(repair.get("output_config")).isEqualTo(first.get("output_config"));
    assertThat(repair.get("messages")).hasSize(3);
    assertThat(repair.get("messages").get(1).toString())
        .contains("\"signature\":\"sig-1\"", "\"role\":\"assistant\"");
    assertThat(repair.get("messages").get(2).get("content").toString()).contains(MISSING_FREE);
  }

  @Test
  void shouldAskForAShorterReplyWhenTheFirstIsCutOff() {
    // given
    anthropic.stubConversation(cutOff(VALID), endTurn(VALID));

    // when
    var reply = stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(anthropic.messageRequests().getLast().get("messages").get(2).toString())
        .contains("cut off at the output token limit; give a shorter reply");
    assertThat(anthropic.messageRequests())
        .extracting(request -> request.get("max_tokens").asInt())
        .containsExactly(8192, 16384);
  }

  @Test
  void shouldNotSendAnEmptyAssistantMessageBack() {
    // given
    anthropic.stubConversation(emptyReply(), endTurn(VALID));

    // when
    var reply = stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(anthropic.messageRequests().getLast().get("messages"))
        .allMatch(message -> "user".equals(message.get("role").asString()));
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains("the reply was empty");
  }

  @Test
  void shouldStopOnARefusalWithoutRepairOrFallback() {
    // given
    anthropic.stubConversation(refusal());

    // when
    var reply = stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Stopped<>(RunOutcome.MODEL_REFUSED));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @ParameterizedTest
  @ValueSource(strings = {"Ask jane\\u0040example.com", "Call:\\n+351 21 123 4567"})
  void shouldStopWhenTheOutputGuardRefusesAReply(String note) {
    // given
    anthropic.stubConversation(
        endTurn("{\"ships\":[],\"free\":1,\"note\":\"%s\"}".formatted(note)));

    // when
    var reply = stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Stopped<>(RunOutcome.GUARD_TRIPPED));
  }

  @Test
  void shouldAskTheFallbackModelForTheSameSchemaAndRepairThere() {
    // given
    anthropic.stubFailureFor(DEFAULT_MODEL, 529);
    anthropic.stubConversationFor(FALLBACK_MODEL, endTurn(WITHOUT_FREE), endTurn(VALID));
    var run = runOfSteps(5);

    // when
    var reply = stages.call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(run.usage().steps()).isEqualTo(2);
    assertThat(run.calls()).extracting(ModelCall::model).containsOnly(FALLBACK_MODEL).hasSize(2);
    assertThat(anthropic.messageRequestsFor(DEFAULT_MODEL)).hasSize(4);
    assertThat(anthropic.messageRequestsFor(FALLBACK_MODEL))
        .hasSize(2)
        .extracting(request -> request.get("output_config"))
        .containsOnly(anthropic.messageRequestsFor(DEFAULT_MODEL).getFirst().get("output_config"));
  }

  @Test
  void shouldKeepTheFallbackModelsThinkingInALaterStagesRepair() {
    // given
    anthropic.stubFailureFor(DEFAULT_MODEL, 529);
    anthropic.stubConversationFor(
        FALLBACK_MODEL,
        endTurn(WITHOUT_FREE),
        endTurn(VALID),
        withThinking(endTurn(WITHOUT_FREE), "let me look", "sig-2"),
        endTurn(VALID));
    var run = runOfSteps(5);
    stages.call(run, MESSAGES, INPUT, berths());
    var laterStage =
        List.<Message>of(new SystemMessage("You list berths."), new UserMessage("And tomorrow?"));

    // when
    var reply = stages.call(run, laterStage, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(
            anthropic
                .messageRequestsFor(FALLBACK_MODEL)
                .getLast()
                .get("messages")
                .get(1)
                .toString())
        .contains("\"signature\":\"sig-2\"");
  }

  @Test
  void shouldThrowWhenBothModelsAreDown() {
    // given
    anthropic.stubFailure(529);
    var run = runOfSteps(5);

    // when/then
    assertThatThrownBy(() -> stages.call(run, MESSAGES, INPUT, berths()))
        .isInstanceOf(ModelUnavailableException.class)
        .hasMessageContaining(run.id().toString());
  }

  @Test
  void shouldNameTheStageAndItsInputInEveryRequestOfACall() {
    // given
    anthropic.stubConversation(endTurn(WITHOUT_FREE), endTurn(VALID));

    // when
    stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(anthropic.messageHeaders("X-Stage")).containsExactly("berths", "berths");
    assertThat(anthropic.messageHeaders("X-Stage-Input")).containsExactly("items=1,2", "items=1,2");
    assertThat(anthropic.messageRequests())
        .noneMatch(request -> request.toString().contains("items=1,2"))
        .noneMatch(request -> request.toString().contains("X-Stage"));
  }

  @Test
  void shouldNameTheStageAndItsInputToTheFallbackModel() {
    // given
    anthropic.stubFailureFor(DEFAULT_MODEL, 529);
    anthropic.stubConversationFor(FALLBACK_MODEL, endTurn(VALID));

    // when
    stages.call(runOfSteps(5), MESSAGES, INPUT, berths());

    // then
    assertThat(anthropic.messageRequestsFor(FALLBACK_MODEL)).hasSize(1);
    assertThat(anthropic.messageHeaders("X-Stage")).hasSize(5).containsOnly("berths");
    assertThat(anthropic.messageHeaders("X-Stage-Input")).hasSize(5).containsOnly("items=1,2");
  }

  @Test
  void shouldReplayARecordingByTheStageAndInputOfEachCall() {
    // given
    var item1 = StageInput.items(List.of(1));
    var item2 = StageInput.items(List.of(2));
    var edited = List.<Message>of(new UserMessage("A prompt edited since the recording."));
    anthropic.replay(recordingOfBerths(Map.of(item1, List.of(1), item2, List.of(2))));
    var second = stages.call(runOfSteps(5), edited, item2, berths());

    // when
    var first = stages.call(runOfSteps(5), edited, item1, berths());

    // then
    assertThat(List.of(first, second)).isEqualTo(List.of(free(1), free(2)));
  }

  @Test
  void shouldReplayEachVoteOnceWhenIdenticalCallsRunAtOnce() {
    // given
    anthropic.replay(recordingOfBerths(Map.of(INPUT, List.of(1, 2, 3))));

    // when
    var votes = callAtOnce(stages, 3);

    // then
    assertThat(votes).containsExactlyInAnyOrder(free(1), free(2), free(3));
  }

  @Test
  void shouldNeitherRetryNorFallBackOnAnUnrecordedCall() {
    // given
    anthropic.replay(recordingOfBerths(Map.of(StageInput.items(List.of(1)), List.of(1))));

    // when/then
    assertThatThrownBy(() -> stages.call(runOfSteps(5), MESSAGES, INPUT, berths()))
        .hasMessageContaining("No recorded reply for stage berths, input items=1,2, occurrence 1");
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThatThrownBy(anthropic::failOnUnrecordedRequests)
        .hasMessage("No recorded reply for stage berths, input items=1,2, occurrence 1");
  }
}
