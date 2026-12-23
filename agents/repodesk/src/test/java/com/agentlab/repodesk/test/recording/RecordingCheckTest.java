package com.agentlab.repodesk.test.recording;

import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.JEV;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.OPUS;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.answered;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.decision;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.finalAnswer;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.replied;
import static com.agentlab.repodesk.test.recording.RecordedScenario.CODE_QUESTION;
import static com.agentlab.repodesk.test.recording.RecordedScenario.FOLLOW_UP;
import static com.agentlab.repodesk.test.recording.RecordedScenario.NOT_FOUND;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_CHAT;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_QUESTION;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.slack.test.SlackAction;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordingCheckTest {

  private static final String GOOD =
      "At most 40. Sources: src/main/java/com/acme/shop/CheckoutLimits.java";
  private final RecordingCheck check = new RecordingCheck(OPUS, JEV);

  @Test
  void shouldAcceptAnAnswerWithItsWordsAndItsSource() {
    // when
    var problems = check.problems(CODE_QUESTION, answered(CODE_QUESTION, GOOD));

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameTheWordsThatAreMissing() {
    // when
    var problems = check.problems(NOT_FOUND, answered(NOT_FOUND, "Two years."));

    // then
    assertThat(problems)
        .containsExactly("no \"I could not find this in acme/shop:\" in the reply: Two years.");
  }

  @Test
  void shouldRefuseARunThatNeededItsRepair() {
    // given
    var run =
        new RecordedRun(
            List.of(replied(CODE_QUESTION, GOOD)),
            List.of(finalAnswer(), finalAnswer()),
            List.of());

    // when
    var problems = check.problems(CODE_QUESTION, run);

    // then
    assertThat(problems).containsExactly("final answers: expected one of [1], got 2");
  }

  @Test
  void shouldRefuseRepliesOfOtherModels() {
    // given
    var other = new RecordingCheck("claude-sonnet-5-5", "jev-2");
    var run =
        new RecordedRun(
            List.of(replied(SCREENED_QUESTION, GOOD)),
            List.of(finalAnswer()),
            List.of(decision("answer")));

    // when
    var problems = other.problems(SCREENED_QUESTION, run);

    // then
    assertThat(problems)
        .containsExactly(
            "a reply came from \"claude-opus-5-5\", not the pinned claude-sonnet-5-5",
            "a reply came from \"jev-1.16.0\", not the pinned jev-2");
  }

  @Test
  void shouldNameBothDecisionsWhenJevDecidesOtherwise() {
    // given
    var offered = SlackAction.reacted("C123ABC456", "1766142000.000005", "eyes");
    var run = new RecordedRun(List.of(offered), List.of(), List.of(decision("offer")));

    // when
    var problems = check.problems(SCREENED_QUESTION, run);

    // then
    assertThat(problems)
        .containsExactly(
            "screening: expected [answer], got [offer]",
            "expected 1 reply in the thread, got []",
            "final answers: expected one of [1], got 0");
  }

  @Test
  void shouldAcceptSilenceAfterAChatMessage() {
    // given
    var run =
        new RecordedRun(
            List.of(SlackAction.acknowledged("e1")), List.of(), List.of(decision("ignore")));

    // when
    var problems = check.problems(SCREENED_CHAT, run);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldRefuseAReplyToAChatMessage() {
    // given
    var run =
        new RecordedRun(
            List.of(replied(SCREENED_CHAT, "Enjoy!")),
            List.of(finalAnswer()),
            List.of(decision("ignore")));

    // when
    var problems = check.problems(SCREENED_CHAT, run);

    // then
    assertThat(problems)
        .hasSize(2)
        .anyMatch(problem -> problem.startsWith("expected nothing in Slack, got "))
        .contains("final answers: expected one of [0], got 1");
  }

  @Test
  void shouldRefuseAnAnswerOutsideTheThread() {
    // when
    var problems = check.problems(FOLLOW_UP, answered(CODE_QUESTION, GOOD));

    // then
    assertThat(problems).containsExactly("expected 1 reply in the thread, got []");
  }

  @Test
  void shouldRefuseARunThatHadToBeReminded() {
    // given
    var run =
        new RecordedRun(
            List.of(replied(CODE_QUESTION, GOOD)),
            List.of(reply(endTurn("Let me see.")), finalAnswer()),
            List.of());

    // when
    var problems = check.problems(CODE_QUESTION, run);

    // then
    assertThat(problems).containsExactly("a reply called no tool, its stop reason is end_turn");
  }

  @Test
  void shouldRefuseAReplyThatMayIdentifyTheAccount() {
    // given
    var run =
        new RecordedRun(
            List.of(),
            List.of(),
            List.of(
                reply(
                    decision("ignore")
                        .toString()
                        .replace("jev-1.16.0\",", "jev-1.16.0\",\"trace\":\"req_12\","))));

    // when
    var problems = check.problems(SCREENED_CHAT, run);

    // then
    assertThat(problems).containsExactly("it holds \"req_\", which may identify the account");
  }

  @Test
  void shouldAcceptOneRepairWhenNothingWasFound() {
    // given
    var run =
        new RecordedRun(
            List.of(replied(NOT_FOUND, "I could not find this in acme/shop: a warranty")),
            List.of(finalAnswer(), finalAnswer()),
            List.of());

    // when
    var problems = check.problems(NOT_FOUND, run);

    // then
    assertThat(problems).isEmpty();
  }
}
