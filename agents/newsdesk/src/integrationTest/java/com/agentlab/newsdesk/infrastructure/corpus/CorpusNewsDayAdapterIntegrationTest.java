package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.DEADLINE_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.EMPTY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.FAILING_FEEDS_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.INJECTION_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.LATE_REPAIR_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NEAR_DUPLICATE_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NOT_READY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.TOO_MANY_GAPS_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.NotCaptured;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class CorpusNewsDayAdapterIntegrationTest extends NewsdeskIntegrationTest {

  @Autowired private NewsDayProvider newsDays;

  static Stream<Arguments> fixtureDays() {
    return Stream.of(
        arguments("2026-02-03", EMPTY_DAY),
        arguments("2026-02-10", ORDINARY_DAY),
        arguments("2026-02-13", QUIET_DAY),
        arguments("2026-02-17", INJECTION_DAY),
        arguments("2026-02-20", BUSY_DAY),
        arguments("2026-02-24", NEAR_DUPLICATE_DAY),
        arguments("2026-03-03", FAILING_FEEDS_DAY),
        arguments("2026-03-10", PARTIAL_DAY),
        arguments("2026-03-17", LATE_REPAIR_DAY),
        arguments("2026-03-24", DEADLINE_DAY),
        arguments("2026-03-31", TOO_MANY_GAPS_DAY),
        arguments("2026-04-07", NOT_READY_DAY));
  }

  @ParameterizedTest
  @MethodSource("fixtureDays")
  void shouldGiveStateOfFixtureDayFromDefaultCorpus(LocalDate date, NewsDayState expected) {
    // when
    var state = newsDays.newsDay(date);

    // then
    assertThat(state).usingRecursiveComparison().isEqualTo(expected);
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-02-01", "2026-04-08"})
  void shouldNotBeCapturedOutsideDefaultCorpus(LocalDate date) {
    // when
    var state = newsDays.newsDay(date);

    // then
    assertThat(state).isEqualTo(new NotCaptured(date));
  }
}
