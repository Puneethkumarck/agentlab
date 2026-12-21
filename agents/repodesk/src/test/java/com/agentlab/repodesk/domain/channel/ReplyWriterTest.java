package com.agentlab.repodesk.domain.channel;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.TABLE;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.answer;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.answerWith;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.ModelServerException;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ReplyWriterTest {

  private static final Source README = new Source("README.md", "https://github.com/acme/shop/r");
  private static final Source OLD = new Source("plans/old/limits.md", "https://github.com/acme/o");
  private static final Source NEAR = new Source("plans/older.md", "https://github.com/acme/n");
  private static final RunId RUN = RunId.random();

  private final ReplyWriter writer =
      new ReplyWriter(new RepositoryName("acme", "shop"), new OldPlans("plans/old"));

  @Test
  void shouldGiveThePartsAndTheCitedSourcesInOrderAndOnce() {
    // given
    var run = AnswerRun.answered(RUN, answer(2, 1, 2), List.of(README, NEAR, OLD));
    var expected = new Reply("Plain", "Details", null, List.of(NEAR, README), "");

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(expected);
  }

  @Test
  void shouldPassTheTableOn() {
    // given
    var run = AnswerRun.answered(RUN, answerWith(TABLE), List.of(README));
    var expected = new Reply("Plain", "Details", TABLE, List.of(README), "");

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(expected);
  }

  @Test
  void shouldSayThatAnAnswerRestsOnlyOnAnOldPlan() {
    // given
    var run = AnswerRun.answered(RUN, answer(1), List.of(OLD));
    var expected = new Reply("Plain", "Details", null, List.of(OLD), ReplyWriter.OLD_PLAN);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(expected);
  }

  @Test
  void shouldNotCallItAnOldPlanBesideACurrentFile() {
    // given
    var run = AnswerRun.answered(RUN, answer(1, 2), List.of(OLD, README));

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply.note()).isEmpty();
  }

  @Test
  void shouldNameTheMissingPartWhenNothingWasFound() {
    // given
    var run = new AnswerRun.NotFound(RUN, "the refund limit");
    var expected = Reply.of("I could not find this in acme/shop: the refund limit");

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
    "STEP_LIMIT, a smaller question",
    "BUDGET_EXHAUSTED, a smaller question",
    "TIMEOUT, a smaller question",
    "STAGNATED, a smaller question",
    "INVALID_ANSWER, back with sources",
    "GUARD_TRIPPED, must not pass on",
    "MODEL_REFUSED, declined this question"
  })
  void shouldSayWhyARunHasNoAnswer(RunOutcome outcome, String said) {
    // given
    var run = new AnswerRun.Stopped(RUN, outcome);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply.plain()).contains(said, "lease ask");
  }

  @Test
  void shouldNotSayNotFoundWhenGitHubCouldNotBeRead() {
    // given
    var run = new AnswerRun.Unread(RUN, RunOutcome.TIMEOUT, null);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(Reply.of(ReplyWriter.GITHUB_UNREAD));
  }

  @Test
  void shouldNameTheMissingPartWhenGitHubCouldNotBeRead() {
    // given
    var run = new AnswerRun.Unread(RUN, RunOutcome.NOT_FOUND, "the tools of the agent");

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply)
        .isEqualTo(
            Reply.of(ReplyWriter.GITHUB_UNREAD + " What is missing: the tools of the agent"));
  }

  static Stream<Arguments> failures() {
    var cause = new IllegalStateException("a detail");
    return Stream.of(
        arguments(ModelUnavailableException.forRun(RUN, cause), ReplyWriter.MODEL_DOWN),
        arguments(ModelServerException.forRun(RUN, cause), ReplyWriter.BROKEN),
        arguments(cause, ReplyWriter.BROKEN),
        arguments(
            SlackClientException.refused("conversations.replies", "missing_scope"),
            ReplyWriter.THREAD_UNREAD),
        arguments(
            SlackServerException.of("conversations.replies", cause), ReplyWriter.THREAD_UNREAD));
  }

  @ParameterizedTest
  @MethodSource("failures")
  void shouldSayWhatToDoAfterAFailureWithoutItsDetail(RuntimeException failure, String expected) {
    // when
    var reply = writer.write(failure);

    // then
    assertThat(reply).isEqualTo(Reply.of(expected));
  }

  @ParameterizedTest
  @CsvSource(
      value = {
        "Das habe ich in acme/shop nicht gefunden: die Grenze|Das habe ich in acme/shop nicht gefunden: die Grenze",
        "acme/shop では見つかりませんでした：返金の上限|acme/shop では見つかりませんでした：返金の上限",
        "die Grenze|I could not find this in acme/shop: die Grenze",
        "the limit of acme/shop|I could not find this in acme/shop: the limit of acme/shop",
        "in acme/shop:|I could not find this in acme/shop: in acme/shop:",
        "the limit: none in acme/shop|I could not find this in acme/shop: the limit: none in acme/shop"
      },
      delimiter = '|')
  void shouldKeepAnIntroductionInTheLanguageOfTheQuestion(String missingPart, String expected) {
    // given
    var run = new AnswerRun.NotFound(RUN, missingPart);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(Reply.of(expected));
  }

  @Test
  void shouldNameOnlyWhatIsMissingWhenGitHubCouldNotBeRead() {
    // given
    var missing = "Das habe ich in acme/shop nicht gefunden: die Grenze";
    var run = new AnswerRun.Unread(RUN, RunOutcome.NOT_FOUND, missing);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply)
        .isEqualTo(Reply.of(ReplyWriter.GITHUB_UNREAD + " What is missing: die Grenze"));
  }
}
