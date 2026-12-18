package com.agentlab.research.infrastructure.client.wikipedia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.research.domain.exceptions.WikipediaServerException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class WikipediaRetryTest {

  private static final RuntimeException CAUSE = new RuntimeException("429");

  private final WikipediaRetry retry =
      new WikipediaRetry(Duration.ofSeconds(3), Duration.ofSeconds(5));

  @Test
  void shouldCapDoubledRateLimitDelayAtMaxWait() {
    // given
    var noRetryAfter = WikipediaServerException.rateLimited("page", null, CAUSE);

    // when
    var waits = List.of(retry.waitMillis(noRetryAfter, 0), retry.waitMillis(noRetryAfter, 1));

    // then
    assertThat(waits).containsExactly(3000L, 5000L);
  }

  @Test
  void shouldNotRetryRetryAfterTooLargeForMillis() {
    // given
    var attempts = new AtomicInteger();
    var huge =
        WikipediaServerException.rateLimited("page", Duration.ofSeconds(Long.MAX_VALUE), CAUSE);

    // when/then
    assertThatThrownBy(() ->
            retry.call(() -> {
              attempts.incrementAndGet();
              throw huge;
            }))
        .isSameAs(huge);
    assertThat(attempts).hasValue(1);
  }

  @Test
  void shouldRejectRateLimitDelayNotLongerThanServerErrorBackoff() {
    // when/then
    assertThatThrownBy(() -> new WikipediaRetry(Duration.ofMillis(500), Duration.ofSeconds(5)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "application.clients.wikipedia.rate-limit-delay must be longer than 500 ms, the"
                + " longest back-off after a 5xx");
  }
}
