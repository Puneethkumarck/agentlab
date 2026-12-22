package com.agentlab.coach.test.recording;

import static com.agentlab.coach.test.fixtures.PlayedFixtures.MEASURED;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.RUN;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.played;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.turn;
import static com.agentlab.coach.test.fixtures.RecordedReplyFixtures.from;
import static com.agentlab.coach.test.fixtures.RecordedReplyFixtures.replies;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.eval.Expectation;
import com.agentlab.coach.test.eval.PlayedScenario;
import com.agentlab.coach.test.eval.PlayedStep;
import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.fixtures.PlayedFixtures;
import com.agentlab.coach.test.fixtures.ReplyFixtures;
import com.agentlab.coach.test.fixtures.ScenarioFixtures;
import com.agentlab.platform.run.RunOutcome;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingCheckTest {

  private static final String MODEL = "claude-opus-5-5";
  private static final Scenario SCENARIO =
      ScenarioFixtures.scenario(
          new Step("Hi", null, null, Expectation.builder().outcome(RunOutcome.ANSWERED).build()));
  private static final PlayedStep CLOSED =
      PlayedStep.builder().episode("It was about the wind.").measured(MEASURED).build();
  private static final PlayedScenario PLAYED = played(SCENARIO, turn("Hello."), CLOSED);

  private final RecordingCheck check = new RecordingCheck(MODEL);

  @Test
  void shouldFindNothingWrongWithAGoodRun() {
    // given
    var replies = replies(reply("toolu_1", "Hello."), endTurn("An episode"));

    // when
    var problems = check.problems(SCENARIO, PLAYED, replies);

    // then
    assertThat(problems).isEmpty();
  }

  @ParameterizedTest
  @MethodSource
  void shouldNameWhatIsWrong(PlayedScenario played, List<JsonNode> replies, String problem) {
    // when
    var problems = check.problems(SCENARIO, played, replies);

    // then
    assertThat(problems).containsExactly(problem);
  }

  static Stream<Arguments> shouldNameWhatIsWrong() {
    var good = reply("toolu_1", "Hello.");
    var missed = PlayedFixtures.step(ReplyFixtures.ended(RUN, RunOutcome.STEP_LIMIT, "AGL"));
    return Stream.of(
        Arguments.of(
            new PlayedScenario(SCENARIO.input(), List.of(), "no reply", BigDecimal.ZERO),
            replies(good),
            "it broke off: no reply"),
        Arguments.of(
            played(SCENARIO, missed, CLOSED),
            replies(good, endTurn("An episode")),
            "step 1 STEP_LIMIT, not ANSWERED"),
        Arguments.of(
            played(SCENARIO, turn("Hello."), CLOSED.toBuilder().episode(null).build()),
            replies(good),
            "episodes: expected 1, got 0"),
        Arguments.of(
            PLAYED, replies(good, good, endTurn("An episode")), "final answers: expected 1, got 2"),
        Arguments.of(
            PLAYED,
            replies(endTurn("Hello."), good, endTurn("An episode")),
            "replies without a tool call: expected 1, got 2, so one was a reminder or a repair"),
        Arguments.of(
            PLAYED,
            List.of(replies(good).getFirst(), from("claude-sonnet-5-5")),
            "a reply came from \"claude-sonnet-5-5\", not the pinned claude-opus-5-5"),
        Arguments.of(
            PLAYED,
            replies(good, endTurn("req_011")),
            "it holds \"req_\", which may identify the account"));
  }
}
