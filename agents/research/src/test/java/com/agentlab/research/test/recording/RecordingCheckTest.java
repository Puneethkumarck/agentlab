package com.agentlab.research.test.recording;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.recording.RecordedScenario.EXCHANGE_RATE;
import static com.agentlab.research.test.recording.RecordedScenario.NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordingCheckTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String PINNED = "claude-opus-5-5";
  private static final JsonNode RATE_CALL =
      reply(
          toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"));
  private static final JsonNode ANSWER =
      reply(toolUse("toolu_2", "final_answer", "{\"answer\":\"8.51 EUR.\",\"citations\":[0]}"));

  @Test
  void shouldPassARunAlongTheScenariosPath() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameTheWrongOutcome() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), 1, List.of());

    // when
    var problems = RecordingCheck.problems(NOT_FOUND, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly(
            "outcome: expected NOT_FOUND, got ANSWERED",
            "tools: expected [wiki_search], called [exchange_rate]");
  }

  @Test
  void shouldNameAnAnswerWithoutCitations() {
    // given
    var run = new RecordedRun("ANSWERED", 0, List.of(RATE_CALL, ANSWER), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems).containsExactly("outcome: answered without citations");
  }

  @Test
  void shouldNameAnUnmatchedToolRequest() {
    // given
    var run =
        new RecordedRun(
            "ANSWERED",
            1,
            List.of(RATE_CALL, ANSWER),
            1,
            List.of("GET /frankfurter/v1/latest?base=NOK&symbols=USD"));

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("unmatched tool request: GET /frankfurter/v1/latest?base=NOK&symbols=USD");
  }

  @Test
  void shouldNameAReplyFromAnotherModel() {
    // given
    var fallback = (ObjectNode) ANSWER.deepCopy();
    fallback.put("model", "claude-sonnet-5-5");
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, fallback), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("reply 2 came from claude-sonnet-5-5, not the pinned claude-opus-5-5");
  }

  @Test
  void shouldNameToolsThatNeverReachedTheStubs() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), 0, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("no tool request reached the stubs: the tools are not on WireMock");
  }

  @Test
  void shouldNameARepairTurn() {
    // given
    var badAnswer =
        reply(toolUse("toolu_2", "final_answer", "{\"answer\":\"8.51 EUR.\",\"citations\":[3]}"));
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, badAnswer, ANSWER), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("reply 2 calls final_answer before the last reply (a repair turn)");
  }

  @Test
  void shouldNameAReminderTurn() {
    // given
    var run =
        new RecordedRun(
            "ANSWERED", 1, List.of(RATE_CALL, reply(endTurn("8.51")), ANSWER), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems).containsExactly("reply 2 calls no tool (a reminder turn)");
  }

  @Test
  void shouldNameALastReplyThatDoesNotOnlyAnswer() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, RATE_CALL), 1, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("the last reply calls [exchange_rate], not only final_answer");
  }

  private static JsonNode reply(String body) {
    return JSON.readTree(body);
  }
}
