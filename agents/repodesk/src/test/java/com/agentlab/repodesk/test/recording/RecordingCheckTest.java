package com.agentlab.repodesk.test.recording;

import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.JEV;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.OPUS;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.answered;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.decision;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.finalAnswer;
import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.replied;
import static com.agentlab.repodesk.test.recording.RecordedScenario.CODE_QUESTION;
import static com.agentlab.repodesk.test.recording.RecordedScenario.NOT_FOUND;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_CHAT;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_QUESTION;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.slack.SlackAction;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordingCheckTest {

  private static final String GOOD =
      "At most 40. Sources: src/main/java/com/acme/shop/CheckoutLimits.java";
  private final RecordingCheck check = new RecordingCheck(OPUS, JEV);

  @Test
  void shouldAcceptAnAnswerWithItsWordsAndItsSource() {
    // when
    var problems = check.problems(CODE_QUESTION, answered(GOOD));

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameTheWordsThatAreMissing() {
    // when
    var problems = check.problems(NOT_FOUND, answered("One point for each euro."));

    // then
    assertThat(problems)
        .containsExactly(
            "no \"I could not find this in acme/shop:\" in the reply: One point for each euro.");
  }

  @Test
  void shouldRefuseARunThatNeededItsRepair() {
    // given
    var run =
        new RecordedRun(List.of(replied(GOOD)), List.of(finalAnswer(), finalAnswer()), List.of());

    // when
    var problems = check.problems(CODE_QUESTION, run);

    // then
    assertThat(problems).containsExactly("expected 1 final answers, so no repair, got 2");
  }

  @Test
  void shouldRefuseRepliesOfOtherModels() {
    // given
    var other = new RecordingCheck("claude-sonnet-5-5", "jev-2");
    var run =
        new RecordedRun(
            List.of(replied(GOOD)), List.of(finalAnswer()), List.of(decision("answer")));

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
            "expected 1 reply in Slack, got []",
            "expected 1 final answers, so no repair, got 0");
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
            List.of(replied("Enjoy!")), List.of(finalAnswer()), List.of(decision("ignore")));

    // when
    var problems = check.problems(SCREENED_CHAT, run);

    // then
    assertThat(problems)
        .hasSize(2)
        .anyMatch(problem -> problem.startsWith("expected nothing in Slack, got "))
        .contains("expected 0 final answers, so no repair, got 1");
  }
}
