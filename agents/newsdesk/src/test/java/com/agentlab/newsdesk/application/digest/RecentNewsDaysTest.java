package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NOT_READY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.TOO_MANY_GAPS_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecentNewsDaysTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-02-12");

  @Mock private NewsDayProvider newsDays;

  private RecentNewsDays recent;

  @BeforeEach
  void lookTwoDaysBack() {
    recent = new RecentNewsDays(newsDays, new NewsChannelProperties("C1", 20, 2));
  }

  static Stream<NewsDayState> readyDays() {
    return Stream.of(ORDINARY_DAY, PARTIAL_DAY);
  }

  @ParameterizedTest
  @MethodSource("readyDays")
  void shouldTakeTheNewestThatIsReady(NewsDayState ready) {
    // given
    given(newsDays.newsDay(TODAY.minusDays(1))).willReturn(NOT_READY_DAY);
    given(newsDays.newsDay(TODAY.minusDays(2))).willReturn(ready);

    // when
    var day = recent.newestReadyBefore(TODAY);

    // then
    assertThat(day).contains(TODAY.minusDays(2));
  }

  @Test
  void shouldFindNoneWhenNoDayIsReady() {
    // given
    given(newsDays.newsDay(TODAY.minusDays(1))).willReturn(new NewsDayState.NotCaptured(TODAY));
    given(newsDays.newsDay(TODAY.minusDays(2))).willReturn(TOO_MANY_GAPS_DAY);

    // when
    var day = recent.newestReadyBefore(TODAY);

    // then
    assertThat(day).isEmpty();
  }

  @Test
  void shouldListTheEndedDaysOldestFirst() {
    // when
    var days = recent.before(TODAY);

    // then
    assertThat(days).containsExactly(TODAY.minusDays(2), TODAY.minusDays(1));
  }
}
