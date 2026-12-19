package com.agentlab.newsdesk.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.test.fixtures.CaptureCoverage;
import com.agentlab.newsdesk.test.fixtures.FixtureDays;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FixtureCorpusTest {

  private static final CorpusProperties PROPERTIES =
      new CorpusProperties(FixtureDays.DIRECTORY, 500);

  private final CorpusReader reader = new CorpusReader(PROPERTIES, new FeedParser(PROPERTIES));

  @ParameterizedTest
  @ValueSource(strings = {"2026-02-03", "2026-02-10", "2026-02-17", "2026-02-24", "2026-03-03"})
  void shouldReachPastBothEndsOfEachFixtureDay(LocalDate day) {
    // given
    var captures = reader.captures();

    // when
    var gaps = CaptureCoverage.gaps(day, captures);

    // then
    assertThat(gaps).isEmpty();
  }

  @Test
  void shouldFindGapOnDayWithoutCaptures() {
    // given
    var captures = reader.captures();

    // when
    var gaps = CaptureCoverage.gaps(LocalDate.parse("2026-02-06"), captures);

    // then
    assertThat(gaps).containsExactly("no capture on both sides of the day");
  }
}
