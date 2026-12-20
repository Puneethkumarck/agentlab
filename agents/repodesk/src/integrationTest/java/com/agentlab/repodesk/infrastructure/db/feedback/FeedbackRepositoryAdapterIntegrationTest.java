package com.agentlab.repodesk.infrastructure.db.feedback;

import static com.agentlab.repodesk.domain.feedback.Thumb.DOWN;
import static com.agentlab.repodesk.domain.feedback.Thumb.UP;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryEnd;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.DeliveryRepository;
import com.agentlab.repodesk.domain.channel.DeliveryStatus;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.feedback.Downvoted;
import com.agentlab.repodesk.domain.feedback.FeedbackRepository;
import com.agentlab.repodesk.test.config.MovableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@Import(FeedbackRepositoryAdapterIntegrationTest.MovedByHand.class)
class FeedbackRepositoryAdapterIntegrationTest extends AgentIntegrationTest {

  private static final Instant ASKED = Instant.parse("2026-03-05T08:00:00Z");
  private static final Duration A_MINUTE = Duration.ofMinutes(1);
  private static final Delivery IN_CHANNEL =
      new Delivery(
          new MessageRef("C1", "1.2", null), DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
  private static final Delivery IN_THREAD =
      new Delivery(
          new MessageRef("C1", "2.2", "2.1"), DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
  private static final RunId FIRST = RunId.random();
  private static final RunId SECOND = RunId.random();
  private static final Reaction ANNAS = new Reaction("C1", "1.5", "UANNA", "-1");
  private static final Reaction BENS = new Reaction("C1", "1.5", "UBEN", "-1");

  @TestConfiguration
  static class MovedByHand {
    @Bean
    @Primary
    MovableClock movedByHand() {
      return new MovableClock(Instant.parse("2026-03-05T08:00:00Z"));
    }
  }

  @Autowired private MovableClock clock;
  @Autowired private DeliveryRepository deliveries;
  @Autowired private FeedbackRepository feedback;
  @Autowired private DSLContext sql;

  @BeforeEach
  void answerTwoQuestions() {
    clock.reset();
    sql.execute("TRUNCATE repodesk.delivery, repodesk.feedback");
    deliveries.save(IN_CHANNEL);
    deliveries.save(IN_THREAD);
    clock.advance(A_MINUTE);
    deliveries.finish(IN_CHANNEL, DeliveryEnd.answered("1.5", FIRST));
    clock.advance(A_MINUTE);
    deliveries.finish(IN_THREAD, DeliveryEnd.answered("2.5", SECOND));
  }

  @Test
  void shouldSaveAThumbBesideTheRunOfItsAnswer() {
    // when
    var saved = feedback.save(ANNAS, DOWN);

    // then
    assertThat(saved).isTrue();
    assertThat(sql.fetch("SELECT run_id FROM repodesk.feedback").getValues(0, UUID.class))
        .containsExactly(FIRST.value());
  }

  @Test
  void shouldCountAThumbOfAPersonOnce() {
    // given
    feedback.save(ANNAS, DOWN);

    // when
    var again = feedback.save(ANNAS, DOWN);

    // then
    assertThat(again).isFalse();
    assertThat(feedback.count(DOWN)).isEqualTo(1);
  }

  @Test
  void shouldTakeAwayOnlyTheThumbThatWasRemoved() {
    // given
    feedback.save(ANNAS, DOWN);
    feedback.save(ANNAS, UP);
    feedback.save(BENS, DOWN);

    // when
    var removed = feedback.remove(ANNAS, DOWN);

    // then
    assertThat(removed).isTrue();
    assertThat(feedback.count(DOWN)).isEqualTo(1);
    assertThat(feedback.count(UP)).isEqualTo(1);
  }

  @Test
  void shouldNotSaveAThumbOnAReplyWithoutARun() {
    // given
    var held =
        new Delivery(
            new MessageRef("C1", "3.2", null), DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
    deliveries.save(held);
    deliveries.finish(held, DeliveryEnd.replied("3.5"));

    // when
    var saved = feedback.save(new Reaction("C1", "3.5", "UANNA", "-1"), DOWN);

    // then
    assertThat(saved).isFalse();
  }

  @Test
  void shouldNotSaveAThumbOnAMessageOfAPerson() {
    // when
    var saved = feedback.save(new Reaction("C1", "1.2", "UANNA", "-1"), DOWN);

    // then
    assertThat(saved).isFalse();
  }

  @Test
  void shouldListDownvotedAnswersNewestFirst() {
    // given
    feedback.save(ANNAS, DOWN);
    feedback.save(BENS, DOWN);
    feedback.save(new Reaction("C1", "2.5", "UANNA", "-1"), DOWN);

    // when
    var downvoted = feedback.downvoted();

    // then
    assertThat(downvoted)
        .containsExactly(
            new Downvoted(
                "C1", "2.1", "2.5", SECOND, ASKED, ASKED.plus(A_MINUTE).plus(A_MINUTE), 1),
            new Downvoted("C1", "1.2", "1.5", FIRST, ASKED, ASKED.plus(A_MINUTE), 2));
  }

  @Test
  void shouldNotListAnAnswerWithOnlyAThumbsUp() {
    // given
    feedback.save(ANNAS, UP);

    // when
    var downvoted = feedback.downvoted();

    // then
    assertThat(downvoted).isEmpty();
  }
}
