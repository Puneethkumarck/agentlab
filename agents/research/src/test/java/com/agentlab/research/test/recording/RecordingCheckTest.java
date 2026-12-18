package com.agentlab.research.test.recording;

import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.recording.RecordedScenario.EXCHANGE_RATE;
import static com.agentlab.research.test.recording.RecordedScenario.NOT_FOUND;
import static com.agentlab.research.test.recording.RecordedScenario.WIKIPEDIA_ARTICLE;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordingCheckTest {

  private static final String PINNED = "claude-opus-5-5";
  private static final List<String> RATE_REQUEST =
      List.of("/frankfurter/v1/latest?base=NOK&symbols=EUR");
  private static final JsonNode RATE_CALL =
      reply(
          toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"));
  private static final JsonNode ANSWER =
      reply(toolUse("toolu_2", "final_answer", "{\"answer\":\"8.51 EUR.\",\"citations\":[0]}"));

  @Test
  void shouldPassARunAlongTheScenariosPath() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), RATE_REQUEST, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameTheWrongOutcome() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), RATE_REQUEST, List.of());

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
    var run = new RecordedRun("ANSWERED", 0, List.of(RATE_CALL, ANSWER), RATE_REQUEST, List.of());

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
            RATE_REQUEST,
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
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, fallback), RATE_REQUEST, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("reply 2 came from claude-sonnet-5-5, not the pinned claude-opus-5-5");
  }

  @Test
  void shouldNameToolsThatNeverReachedTheStubs() {
    // given
    var run = new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, ANSWER), List.of(), List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly(
            "exchange_rate never reached its stub under /frankfurter/v1: the tool is not on WireMock");
  }

  @Test
  void shouldNameToolCallsOutOfTheScenariosOrder() {
    // given
    var page = reply(toolUse("toolu_1", "wiki_page", "{\"title\":\"Lisbon Oceanarium\"}"));
    var search = reply(toolUse("toolu_2", "wiki_search", "{\"query\":\"Oceanarium\"}"));
    var run =
        new RecordedRun(
            "ANSWERED",
            1,
            List.of(page, search, ANSWER),
            List.of("/wikipedia/w/api.php"),
            List.of());

    // when
    var problems = RecordingCheck.problems(WIKIPEDIA_ARTICLE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly(
            "tool calls: expected [wiki_search, wiki_page] in order, made [wiki_page, wiki_search]");
  }

  @Test
  void shouldNameARepairStep() {
    // given
    var badAnswer =
        reply(toolUse("toolu_2", "final_answer", "{\"answer\":\"8.51 EUR.\",\"citations\":[3]}"));
    var run =
        new RecordedRun(
            "ANSWERED", 1, List.of(RATE_CALL, badAnswer, ANSWER), RATE_REQUEST, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("reply 2 calls final_answer before the last reply (a repair step)");
  }

  @Test
  void shouldNameAReminderStep() {
    // given
    var run =
        new RecordedRun(
            "ANSWERED",
            1,
            List.of(RATE_CALL, reply(endTurn("8.51")), ANSWER),
            RATE_REQUEST,
            List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems).containsExactly("reply 2 calls no tool (a reminder step)");
  }

  @Test
  void shouldNameALastReplyThatDoesNotOnlyAnswer() {
    // given
    var run =
        new RecordedRun("ANSWERED", 1, List.of(RATE_CALL, RATE_CALL), RATE_REQUEST, List.of());

    // when
    var problems = RecordingCheck.problems(EXCHANGE_RATE, PINNED, run);

    // then
    assertThat(problems)
        .containsExactly("the last reply calls [exchange_rate], not only final_answer");
  }
}
