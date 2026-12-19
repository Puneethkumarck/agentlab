package com.agentlab.repodesk.domain.channel;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.answer;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import java.util.List;

import org.junit.jupiter.api.Test;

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
    var expected = new Reply("Plain", "Details", List.of(NEAR, README), "");

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(expected);
  }

  @Test
  void shouldSayThatAnAnswerRestsOnlyOnAnOldPlan() {
    // given
    var run = AnswerRun.answered(RUN, answer(1), List.of(OLD));
    var expected = new Reply("Plain", "Details", List.of(OLD), ReplyWriter.OLD_PLAN);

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

  @Test
  void shouldGiveTheFixedReplyForARunWithoutAnAnswer() {
    // given
    var run = new AnswerRun.Stopped(RUN, RunOutcome.TIMEOUT);

    // when
    var reply = writer.write(run);

    // then
    assertThat(reply).isEqualTo(Reply.of(ReplyWriter.NO_ANSWER));
  }
}
