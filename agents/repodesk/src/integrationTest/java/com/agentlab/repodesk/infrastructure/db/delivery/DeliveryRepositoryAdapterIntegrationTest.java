package com.agentlab.repodesk.infrastructure.db.delivery;

import static com.agentlab.repodesk.domain.channel.DeliveryKind.MENTION;
import static com.agentlab.repodesk.domain.channel.DeliveryKind.MESSAGE;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.IGNORED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.RECEIVED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.WORKING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryEnd;
import com.agentlab.repodesk.domain.channel.DeliveryRepository;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.test.config.MovableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Import(DeliveryRepositoryAdapterIntegrationTest.MovedByHand.class)
class DeliveryRepositoryAdapterIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef REF = new MessageRef("C1", "1.2", "1.1");
  private static final Delivery ASKED = new Delivery(REF, MESSAGE, RECEIVED);
  private static final Delivery TAKEN = new Delivery(REF, MESSAGE, WORKING);
  private static final Duration A_DAY = Duration.ofHours(24);

  static Stream<DeliveryEnd> ends() {
    return Stream.of(
        DeliveryEnd.ignored(),
        DeliveryEnd.failed(),
        DeliveryEnd.failed("1.5"),
        DeliveryEnd.replied("1.5"));
  }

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
  @Autowired private RepodeskProperties properties;
  @Autowired private DSLContext sql;

  @BeforeEach
  void startEmpty() {
    clock.reset();
    sql.execute("DELETE FROM repodesk.delivery");
  }

  @Test
  void shouldSaveAMessageOnce() {
    // when
    var saved = List.of(deliveries.save(ASKED), deliveries.save(ASKED));

    // then
    assertThat(saved).containsExactly(true, false);
    assertThat(deliveries.unfinished()).containsExactly(ASKED);
  }

  @Test
  void shouldSaveAMentionBesideTheMessageWithTheSameId() {
    // given
    deliveries.save(new Delivery(REF, MESSAGE, IGNORED));

    // when
    var saved = deliveries.save(new Delivery(REF, MENTION, RECEIVED));

    // then
    assertThat(saved).isTrue();
    assertThat(deliveries.unfinished()).containsExactly(new Delivery(REF, MENTION, RECEIVED));
  }

  @Test
  void shouldListWhatIsUnfinishedOldestFirst() {
    // given
    var later = new Delivery(new MessageRef("C1", "1.3", null), MENTION, RECEIVED);
    deliveries.save(later);
    deliveries.save(ASKED);
    deliveries.working(ASKED);
    deliveries.save(new Delivery(new MessageRef("C1", "1.4", null), MESSAGE, IGNORED));

    // when
    var unfinished = deliveries.unfinished();

    // then
    assertThat(unfinished).containsExactly(TAKEN, later);
  }

  @Test
  void shouldKeepTheReplyAndTheRunOfAnAnswer() {
    // given
    var run = RunId.random();
    deliveries.save(ASKED);

    // when
    deliveries.finish(ASKED, DeliveryEnd.answered("1.5", run));

    // then
    assertThat(deliveries.unfinished()).isEmpty();
    assertThat(deliveries.recordedReplies("C1", List.of("1.4", "1.5"))).containsExactly("1.5");
    assertThat(sql.fetchValue("SELECT run_id::text FROM repodesk.delivery"))
        .isEqualTo(run.toString());
  }

  @Test
  void shouldNotChangeWhatIsFinished() {
    // given
    deliveries.save(ASKED);
    deliveries.finish(ASKED, DeliveryEnd.replied("1.5"));

    // when
    deliveries.finish(ASKED, DeliveryEnd.failed());

    // then
    assertThat(sql.fetchValue("SELECT status || reply_ts FROM repodesk.delivery"))
        .isEqualTo("ANSWERED1.5");
  }

  @Test
  void shouldGiveAnOfferOnce() {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);

    // when
    var taken = List.of(deliveries.takeOffer("C1", "1.2"), deliveries.takeOffer("C1", "1.2"));

    // then
    assertThat(taken).containsExactly(Optional.of(TAKEN), Optional.empty());
  }

  @Test
  void shouldGiveAnOfferToOneOfManyAtOnce() throws InterruptedException, ExecutionException {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);
    var tries =
        IntStream.range(0, 50)
            .mapToObj(_ -> (Callable<Optional<Delivery>>) () -> deliveries.takeOffer("C1", "1.2"))
            .toList();
    var taken = 0;

    // when
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      for (var one : threads.invokeAll(tries)) {
        taken += one.get().isPresent() ? 1 : 0;
      }
    }

    // then
    assertThat(taken).isEqualTo(1);
  }

  @Test
  void shouldGiveAnOfferUpToTheLastMoment() {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);
    clock.advance(A_DAY);

    // when
    var taken = deliveries.takeOffer("C1", "1.2");

    // then
    assertThat(taken).contains(TAKEN);
  }

  @Test
  void shouldNotGiveAnOfferThatHasEnded() {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);
    clock.advance(A_DAY.plusMillis(1));

    // when
    var taken = deliveries.takeOffer("C1", "1.2");

    // then
    assertThat(taken).isEmpty();
  }

  @Test
  void shouldTellOffersInOtherChannelsApart() {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);

    // when
    var taken = deliveries.takeOffer("C2", "1.2");

    // then
    assertThat(taken).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("ends")
  void shouldNotPickUpWhatIsFinished(DeliveryEnd end) {
    // given
    deliveries.save(ASKED);
    deliveries.finish(ASKED, end);

    // when
    var unfinished = deliveries.unfinished();

    // then
    assertThat(unfinished).isEmpty();
  }

  @Test
  void shouldWithdrawAnOffer() {
    // given
    deliveries.save(ASKED);
    deliveries.offer(ASKED);

    // when
    deliveries.finish(ASKED, DeliveryEnd.ignored());

    // then
    assertThat(deliveries.takeOffer("C1", "1.2")).isEmpty();
    assertThat(deliveries.unfinished()).isEmpty();
  }

  @Test
  void shouldSayThatTheDatabaseIsAway() {
    // given
    var nowhere = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/nowhere");
    var away =
        new DeliveryRepositoryAdapter(DSL.using(nowhere, SQLDialect.POSTGRES), clock, properties);

    // when/then
    assertThatThrownBy(() -> away.save(ASKED)).isInstanceOf(DatabaseUnavailableException.class);
  }
}
