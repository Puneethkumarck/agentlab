package com.agentlab.newsdesk.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.newsday.NewsDayCompleteness;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.Complete;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.TooManyGaps;
import com.agentlab.newsdesk.test.fixtures.FixtureDays;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FixtureCorpusTest {

  private static final CorpusProperties PROPERTIES =
      new CorpusProperties(FixtureDays.DIRECTORY, 500);

  private final CorpusNewsDayAdapter newsDays =
      new CorpusNewsDayAdapter(
          new CorpusReader(PROPERTIES, new FeedParser(PROPERTIES)),
          new NewsDayCompleteness(Duration.ofDays(2), new BigDecimal("0.5")));

  @ParameterizedTest
  @ValueSource(strings = {"2026-02-03", "2026-02-10", "2026-02-17", "2026-02-24", "2026-03-03"})
  void shouldReachPastBothEndsOfEachFixtureDay(LocalDate day) {
    // when
    var state = newsDays.newsDay(day);

    // then
    assertThat(state).isInstanceOf(Complete.class);
  }

  @Test
  void shouldFindGapOnDayWithoutCaptures() {
    // when
    var state = newsDays.newsDay(LocalDate.parse("2026-02-06"));

    // then
    assertThat(state).isInstanceOf(TooManyGaps.class);
  }
}
