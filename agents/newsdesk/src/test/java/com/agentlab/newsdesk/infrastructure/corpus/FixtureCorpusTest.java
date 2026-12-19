package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.domain.newsday.GapReason.NOT_CAPTURED_AFTER_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.EMPTY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.FAILING_FEEDS_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.INJECTION_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NEAR_DUPLICATE_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.NewsDayCompleteness;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.TooManyGaps;
import com.agentlab.newsdesk.test.fixtures.FixtureDays;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class FixtureCorpusTest {

  private static final CorpusProperties PROPERTIES =
      new CorpusProperties(FixtureDays.DIRECTORY, 500);

  private final CorpusNewsDayAdapter newsDays =
      new CorpusNewsDayAdapter(
          new CorpusReader(PROPERTIES, new FeedParser(PROPERTIES)),
          new NewsDayCompleteness(Duration.ofDays(2), new BigDecimal("0.5")));

  static Stream<Arguments> completeDays() {
    return Stream.of(
        arguments("2026-02-03", EMPTY_DAY),
        arguments("2026-02-10", ORDINARY_DAY),
        arguments("2026-02-13", QUIET_DAY),
        arguments("2026-02-17", INJECTION_DAY),
        arguments("2026-02-20", BUSY_DAY),
        arguments("2026-02-24", NEAR_DUPLICATE_DAY),
        arguments("2026-03-03", FAILING_FEEDS_DAY));
  }

  @ParameterizedTest
  @MethodSource("completeDays")
  void shouldReachPastBothEndsOfEachFixtureDay(LocalDate day, NewsDayState expected) {
    // when
    var state = newsDays.newsDay(day);

    // then
    assertThat(state).isEqualTo(expected);
  }

  @Test
  void shouldFindGapOnDayWithoutCaptures() {
    // given
    var day = LocalDate.parse("2026-02-06");

    // when
    var state = newsDays.newsDay(day);

    // then
    assertThat(state)
        .isEqualTo(
            new TooManyGaps(
                day,
                List.of(
                    new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY),
                    new FeedGap("settlements", NOT_CAPTURED_AFTER_DAY))));
  }
}
