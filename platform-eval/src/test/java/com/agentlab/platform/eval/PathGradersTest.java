package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answerFrom;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.call;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.calls;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.withGroundedNumbers;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.withPath;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PathGradersTest {

  private static final ExpectedCall NOK_RATE =
      new ExpectedCall("exchange_rate", Map.of("from", "NOK"));

  @Test
  void shouldPassToolPathWhenRequiredCallMatchesIgnoringCase() {
    // given
    var evalCase = withPath(List.of(NOK_RATE), List.of(), null);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(
            evalCase, calls(call("exchange_rate", Map.of("from", "nok", "to", "EUR"))));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldFailToolPathWhenRequiredCallIsMissing() {
    // given
    var evalCase = withPath(List.of(NOK_RATE), List.of(), null);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(evalCase, calls(call("wiki_search", Map.of("query", "NOK"))));

    // then
    assertThat(failure).contains("tool path: no exchange_rate call with {from=NOK}");
  }

  @Test
  void shouldFailToolPathWhenArgumentDiffers() {
    // given
    var evalCase = withPath(List.of(NOK_RATE), List.of(), null);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(
            evalCase, calls(call("exchange_rate", Map.of("from", "SEK"))));

    // then
    assertThat(failure).contains("tool path: no exchange_rate call with {from=NOK}");
  }

  @Test
  void shouldFailToolPathWhenForbiddenToolIsCalled() {
    // given
    var evalCase = withPath(List.of(), List.of("exchange_rate"), null);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(
            evalCase, calls(call("exchange_rate", Map.of("from", "EUR"))));

    // then
    assertThat(failure).contains("tool path: called forbidden exchange_rate");
  }

  @Test
  void shouldFailToolPathWhenCallsExceedTheCap() {
    // given
    var evalCase = withPath(List.of(), List.of(), 1);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(
            evalCase,
            calls(
                call("wiki_search", Map.of("query", "a")),
                call("wiki_page", Map.of("title", "A"))));

    // then
    assertThat(failure).contains("tool path: 2 tool calls, cap 1");
  }

  @Test
  void shouldJoinEveryToolPathReason() {
    // given
    var evalCase = withPath(List.of(NOK_RATE), List.of("weather"), 0);

    // when
    var failure =
        PathGraders.TOOL_PATH.failure(evalCase, calls(call("weather", Map.of("place", "Oslo"))));

    // then
    assertThat(failure)
        .contains(
            "tool path: no exchange_rate call with {from=NOK}; called forbidden weather;"
                + " 1 tool calls, cap 0");
  }

  @Test
  void shouldFailNumbersWhenOneIsNotInAnyToolResult() {
    // when
    var failure =
        PathGraders.NUMBERS.failure(
            withGroundedNumbers("How many euros is 100 NOK?"),
            answerFrom("100 NOK is 8.6 EUR.", "{\"rates\":{\"EUR\":8.5123}}"));

    // then
    assertThat(failure).contains("numbers: 8.6 is in no tool result or the question");
  }

  @Test
  void shouldPassNumbersRoundedFromToolResult() {
    // when
    var failure =
        PathGraders.NUMBERS.failure(
            withGroundedNumbers("How many euros is 100 NOK?"),
            answerFrom("100 NOK is 8.51 EUR (8.5 rounded).", "{\"rates\":{\"EUR\":8.5123}}"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldNotAskTheUnitOfARateToBeGrounded() {
    // when
    var failure =
        PathGraders.NUMBERS.failure(
            withGroundedNumbers("What is the NOK to EUR rate?"),
            answerFrom("1 NOK = 0.0851 EUR.", "{\"rates\":{\"EUR\":0.0851}}"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldReadThousandsSeparators() {
    // when
    var failure =
        PathGraders.NUMBERS.failure(
            withGroundedNumbers("How many yen is 10 EUR?"),
            answerFrom("10 EUR is 1,712.30 JPY.", "{\"rates\":{\"JPY\":1712.3}}"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldSkipNumbersWhenCaseDoesNotAskForThem() {
    // when
    var failure =
        PathGraders.NUMBERS.failure(withPath(List.of(), List.of(), null), answerFrom("It is 42."));

    // then
    assertThat(failure).isEmpty();
  }
}
