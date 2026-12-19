package com.agentlab.repodesk.infrastructure.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.test.config.MovableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class InMemoryOffersAdapterIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");
  private static final Duration A_DAY = Duration.ofHours(24);

  private final MovableClock clock = new MovableClock(Instant.parse("2026-03-05T08:00:00Z"));

  @Autowired private RepodeskProperties properties;

  private InMemoryOffersAdapter offers;

  @BeforeEach
  void setUp() {
    offers = new InMemoryOffersAdapter(clock, properties);
  }

  @Test
  void shouldGiveAnOfferOnce() {
    // given
    offers.open(MESSAGE);

    // when
    var taken = offers.take("C1", "1.2");

    // then
    assertThat(taken).contains(MESSAGE);
    assertThat(offers.take("C1", "1.2")).isEmpty();
  }

  @Test
  void shouldGiveAnOfferToOneOfManyAtOnce() throws InterruptedException, ExecutionException {
    // given
    offers.open(MESSAGE);
    var tries =
        IntStream.range(0, 50)
            .mapToObj(_ -> (Callable<Optional<MessageRef>>) () -> offers.take("C1", "1.2"))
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
    offers.open(MESSAGE);
    clock.advance(A_DAY);

    // when
    var taken = offers.take("C1", "1.2");

    // then
    assertThat(taken).contains(MESSAGE);
  }

  @Test
  void shouldNotGiveAnOfferThatHasEnded() {
    // given
    offers.open(MESSAGE);
    clock.advance(A_DAY.plusMillis(1));

    // when
    var taken = offers.take("C1", "1.2");

    // then
    assertThat(taken).isEmpty();
  }

  @Test
  void shouldTellOffersInOtherChannelsApart() {
    // given
    offers.open(MESSAGE);

    // when
    var taken = offers.take("C2", "1.2");

    // then
    assertThat(taken).isEmpty();
  }
}
