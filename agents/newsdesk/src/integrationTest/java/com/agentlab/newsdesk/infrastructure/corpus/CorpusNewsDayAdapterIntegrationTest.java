package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.EMPTY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.FAILING_FEEDS_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.INJECTION_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NEAR_DUPLICATE_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

class CorpusNewsDayAdapterIntegrationTest extends NewsdeskIntegrationTest {

  @Autowired private NewsDayProvider newsDays;

  static Stream<NewsDay> fixtureDays() {
    return Stream.of(EMPTY_DAY, ORDINARY_DAY, INJECTION_DAY, NEAR_DUPLICATE_DAY, FAILING_FEEDS_DAY);
  }

  @ParameterizedTest
  @MethodSource("fixtureDays")
  void shouldBuildFixtureDayFromDefaultCorpus(NewsDay expected) {
    // when
    var day = newsDays.newsDay(expected.date());

    // then
    assertThat(day).usingRecursiveComparison().isEqualTo(expected);
  }
}
