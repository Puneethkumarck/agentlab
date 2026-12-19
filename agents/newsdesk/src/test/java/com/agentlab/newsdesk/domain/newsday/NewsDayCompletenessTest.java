package com.agentlab.newsdesk.domain.newsday;

import static com.agentlab.newsdesk.domain.newsday.GapReason.MISSED_BETWEEN_CAPTURES;
import static com.agentlab.newsdesk.domain.newsday.GapReason.NOT_CAPTURED_AFTER_DAY;
import static com.agentlab.newsdesk.domain.newsday.GapReason.NO_ITEMS_CAPTURED;
import static com.agentlab.newsdesk.domain.newsday.GapReason.START_NOT_REACHED;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.DAY_BEFORE_EVENING;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.MORNING;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.NEXT_MORNING;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.NOON;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.SOME_DAY;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.capture;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.dated;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.datedItem;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.feed;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.undated;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.undatedItem;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.newsday.NewsDayState.Complete;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.NotCaptured;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.NotReady;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.Partial;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.TooManyGaps;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NewsDayCompletenessTest {

  private static final Instant MIDNIGHT = Instant.parse("2026-05-12T00:00:00Z");
  private static final Instant NEXT_MIDNIGHT = Instant.parse("2026-05-13T00:00:00Z");
  private static final Instant DEADLINE = Instant.parse("2026-05-15T00:00:00Z");
  private static final CapturedItem OLD = dated("old", "Old", MIDNIGHT.minusSeconds(86_400));
  private static final CapturedItem AT_MIDNIGHT = dated("midnight", "Midnight", MIDNIGHT);
  private static final CapturedItem AFTER_MIDNIGHT =
      dated("after", "After", MIDNIGHT.plusSeconds(1));
  private static final CapturedItem AT_NOON = dated("noon", "Noon", NOON);
  private static final CapturedItem AFTER_NOON =
      dated("afternoon", "Afternoon", NOON.plusSeconds(1));
  private static final CapturedItem FIRST = undated("first", "First");
  private static final CapturedItem SECOND = undated("second", "Second");
  private static final CapturedItem THIRD = undated("third", "Third");
  private static final NewsDay EMPTY_DAY = new NewsDay(SOME_DAY, List.of());

  private final NewsDayCompleteness completeness =
      new NewsDayCompleteness(Duration.ofDays(2), new BigDecimal("0.5"));

  @Nested
  class DatedFeedTests {

    @Test
    void shouldPassWhenEachCaptureReachesBackToTheOneBefore() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", AT_NOON, AT_MIDNIGHT)),
              capture(NEXT_MIDNIGHT, feed("ledger", AT_NOON)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY,
                      List.of(
                          datedItem(1, "ledger", "midnight", "Midnight", MIDNIGHT, NOON),
                          datedItem(2, "ledger", "noon", "Noon", NOON, NOON)))));
    }

    @Test
    void shouldHaveGapWhenStartOfDayIsNotReached() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", AFTER_MIDNIGHT)),
              capture(NEXT_MORNING, feed("ledger", AFTER_MIDNIGHT)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(new NotReady(SOME_DAY, List.of(new FeedGap("ledger", START_NOT_REACHED))));
    }

    @Test
    void shouldHaveGapWhenNotCapturedAfterDay() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger", OLD)),
              capture(NEXT_MIDNIGHT.minusSeconds(60), feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldHaveGapWhenCaptureDoesNotReachBackToTheOneBefore() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", OLD)),
              capture(NEXT_MORNING, feed("ledger", AFTER_NOON)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("ledger", MISSED_BETWEEN_CAPTURES))));
    }

    @Test
    void shouldPassWhenLaterCaptureReachesBackToStartOfDay() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger", OLD)),
              capture(NOON.plusSeconds(60), feed("ledger", AFTER_NOON)),
              capture(NEXT_MORNING, feed("ledger", AFTER_NOON, AT_MIDNIGHT)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY,
                      List.of(
                          datedItem(1, "ledger", "midnight", "Midnight", MIDNIGHT, NEXT_MORNING),
                          datedItem(
                              2,
                              "ledger",
                              "afternoon",
                              "Afternoon",
                              NOON.plusSeconds(1),
                              NOON.plusSeconds(60))))));
    }
  }

  @Nested
  class UndatedFeedTests {

    @Test
    void shouldPassWhenConsecutiveCapturesShareItems() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", FIRST)),
              capture(NOON, feed("authority", SECOND, FIRST)),
              capture(NEXT_MIDNIGHT, feed("authority", THIRD, SECOND)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY, List.of(undatedItem(1, "authority", "second", "Second", NOON)))));
    }

    @Test
    void shouldHaveGapWhenFirstCaptureIsAtStartOfDay() {
      // given
      var captures =
          List.of(
              capture(MIDNIGHT, feed("authority", FIRST)),
              capture(NEXT_MORNING, feed("authority", FIRST)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(new NotReady(SOME_DAY, List.of(new FeedGap("authority", START_NOT_REACHED))));
    }

    @Test
    void shouldHaveGapWhenNotCapturedAfterDay() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", FIRST)),
              capture(NOON, feed("authority", FIRST)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("authority", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldHaveGapWhenConsecutiveCapturesShareNothing() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", FIRST)),
              capture(NOON, feed("authority", SECOND)),
              capture(NEXT_MORNING, feed("authority", SECOND)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("authority", MISSED_BETWEEN_CAPTURES))));
    }
  }

  @Nested
  class FailedFetchTests {

    @Test
    void shouldPassWhenNextCaptureReachesBackPastFailedFetch() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger", OLD)),
              capture(NOON, feed("ledger")),
              capture(NEXT_MORNING, feed("ledger", dated("early", "Early", MORNING))));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY,
                      List.of(datedItem(1, "ledger", "early", "Early", MORNING, NEXT_MORNING)))));
    }

    @Test
    void shouldPassWhenFetchRightBeforeDayFailed() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING.minusSeconds(3600), feed("authority", FIRST)),
              capture(DAY_BEFORE_EVENING, feed("authority")),
              capture(NEXT_MORNING, feed("authority", FIRST)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state).isEqualTo(new Complete(new NewsDay(SOME_DAY, List.of())));
    }

    @Test
    void shouldHaveGapWhenOnlyFetchAfterDayFailed() {
      // given
      var captures =
          List.of(capture(NOON, feed("ledger", OLD)), capture(NEXT_MORNING, feed("ledger")));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldHaveGapWhenEveryFetchFailed() {
      // given
      var captures = List.of(capture(NOON, feed("ledger")), capture(NEXT_MORNING, feed("ledger")));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(new NotReady(SOME_DAY, List.of(new FeedGap("ledger", NO_ITEMS_CAPTURED))));
    }

    @Test
    void shouldIgnoreCaptureOfDatedFeedWithoutAnyDate() {
      // given
      var captures =
          List.of(capture(NOON, feed("ledger", OLD)), capture(NEXT_MORNING, feed("ledger", FIRST)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY))));
    }
  }

  @Nested
  class PagedFeedTests {

    @Test
    void shouldReachBackThroughLastPage() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("tollgate")),
              capture(
                  NEXT_MORNING,
                  feed("tollgate", AFTER_NOON),
                  feed("tollgate", AT_NOON),
                  feed("tollgate", AT_MIDNIGHT)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY,
                      List.of(
                          datedItem(1, "tollgate", "midnight", "Midnight", MIDNIGHT, NEXT_MORNING),
                          datedItem(2, "tollgate", "noon", "Noon", NOON, NEXT_MORNING),
                          datedItem(
                              3,
                              "tollgate",
                              "afternoon",
                              "Afternoon",
                              NOON.plusSeconds(1),
                              NEXT_MORNING)))));
    }

    @Test
    void shouldNotReachPastPageThatFailed() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("tollgate")),
              capture(
                  NEXT_MORNING,
                  feed("tollgate", AFTER_NOON),
                  feed("tollgate"),
                  feed("tollgate", AT_MIDNIGHT)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(new NotReady(SOME_DAY, List.of(new FeedGap("tollgate", START_NOT_REACHED))));
    }

    @Test
    void shouldNotCountCaptureWhoseFirstPageFailed() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("tollgate", OLD)),
              capture(NEXT_MORNING, feed("tollgate"), feed("tollgate", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("tollgate", NOT_CAPTURED_AFTER_DAY))));
    }
  }

  @Nested
  class FrozenDayTests {

    @Test
    void shouldIgnoreEverythingAfterCaptureThatCompletesDay() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger")),
              capture(NEXT_MORNING, feed("ledger", AT_MIDNIGHT)),
              capture(
                  NEXT_MORNING.plusSeconds(3600),
                  feed("ledger", AT_NOON, OLD),
                  feed("bankoffice")));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new Complete(
                  new NewsDay(
                      SOME_DAY,
                      List.of(
                          datedItem(
                              1, "ledger", "midnight", "Midnight", MIDNIGHT, NEXT_MORNING)))));
    }

    @Test
    void shouldIgnoreFeedRetiredBeforeLastCaptureBeforeDay() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING.minusSeconds(3600), feed("retired", OLD)),
              capture(DAY_BEFORE_EVENING, feed("ledger", OLD)),
              capture(NEXT_MORNING, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state).isEqualTo(new Complete(new NewsDay(SOME_DAY, List.of())));
    }

    @Test
    void shouldCountFeedNamedOnlyInLastCaptureBeforeDay() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("ledger", OLD), feed("retired", OLD)),
              capture(NEXT_MORNING, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(SOME_DAY, List.of(new FeedGap("retired", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldBeCompleteWhenCompletedAtDeadline() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger")),
              capture(NEXT_MORNING, feed("ledger")),
              capture(DEADLINE, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state).isEqualTo(new Complete(new NewsDay(SOME_DAY, List.of())));
    }

    @Test
    void shouldNameGapsInFeedOrder() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("tollgate", OLD), feed("ledger", OLD)),
              capture(NEXT_MORNING, feed("tollgate", AFTER_NOON), feed("ledger")));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(
              new NotReady(
                  SOME_DAY,
                  List.of(
                      new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY),
                      new FeedGap("tollgate", MISSED_BETWEEN_CAPTURES))));
    }
  }

  @Nested
  class PastDeadlineTests {

    @Test
    void shouldBePartialWhenExactlyHalfOfFeedsHaveGap() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", OLD), feed("tollgate", OLD)),
              capture(NEXT_MORNING, feed("ledger", AT_NOON, OLD), feed("tollgate", AFTER_NOON)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new Partial(
                  new NewsDay(
                      SOME_DAY,
                      List.of(
                          datedItem(1, "ledger", "noon", "Noon", NOON, NEXT_MORNING),
                          datedItem(
                              2,
                              "tollgate",
                              "afternoon",
                              "Afternoon",
                              NOON.plusSeconds(1),
                              NEXT_MORNING))),
                  List.of(new FeedGap("tollgate", MISSED_BETWEEN_CAPTURES))));
    }

    @Test
    void shouldStayPartialWhenOnlyCaptureAfterDeadlineWouldCompleteDay() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", OLD), feed("tollgate", OLD)),
              capture(NEXT_MORNING, feed("ledger", OLD), feed("tollgate")),
              capture(
                  DEADLINE.plusSeconds(60), feed("ledger", OLD), feed("tollgate", AT_NOON, OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new Partial(EMPTY_DAY, List.of(new FeedGap("tollgate", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldHaveTooManyGapsWhenMoreThanHalfOfFeedsHaveGap() {
      // given
      var captures =
          List.of(
              capture(NOON, feed("ledger", OLD), feed("settlements", OLD), feed("tollgate", OLD)),
              capture(NEXT_MORNING, feed("ledger", OLD), feed("settlements"), feed("tollgate")));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new TooManyGaps(
                  SOME_DAY,
                  List.of(
                      new FeedGap("settlements", NOT_CAPTURED_AFTER_DAY),
                      new FeedGap("tollgate", NOT_CAPTURED_AFTER_DAY))));
    }

    @Test
    void shouldHoldNoItemsOfUndatedFeedWithGap() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("ledger", OLD), feed("authority", FIRST)),
              capture(NOON, feed("ledger", OLD), feed("authority", SECOND, FIRST)),
              capture(NEXT_MORNING, feed("ledger", AT_NOON, OLD), feed("authority", THIRD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new Partial(
                  new NewsDay(
                      SOME_DAY,
                      List.of(datedItem(1, "ledger", "noon", "Noon", NOON, NEXT_MORNING))),
                  List.of(new FeedGap("authority", MISSED_BETWEEN_CAPTURES))));
    }

    @Test
    void shouldHaveTooManyGapsWhenNothingWasCapturedFromDayToDeadline() {
      // given
      var captures = List.of(capture(DAY_BEFORE_EVENING, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, true);

      // then
      assertThat(state)
          .isEqualTo(
              new TooManyGaps(SOME_DAY, List.of(new FeedGap("ledger", NOT_CAPTURED_AFTER_DAY))));
    }
  }

  @Nested
  class NotCapturedTests {

    @Test
    void shouldNotBeCapturedWhenEveryCaptureIsBeforeDay() {
      // given
      var captures = List.of(capture(DAY_BEFORE_EVENING, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state).isEqualTo(new NotCaptured(SOME_DAY));
    }

    @Test
    void shouldNotBeCapturedWhenDayIsBeforeFirstCapture() {
      // given
      var captures =
          List.of(capture(NOON, feed("ledger", OLD)), capture(NEXT_MORNING, feed("ledger", OLD)));

      // when
      var state = completeness.stateOf(SOME_DAY.minusDays(1), captures, false);

      // then
      assertThat(state).isEqualTo(new NotCaptured(SOME_DAY.minusDays(1)));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldNotBeCapturedWhenThereAreNoCaptures(boolean deadlinePassed) {
      // when
      var state = completeness.stateOf(SOME_DAY, List.of(), deadlinePassed);

      // then
      assertThat(state).isEqualTo(new NotCaptured(SOME_DAY));
    }

    @Test
    void shouldJudgeDateOfFirstCaptureByItsGaps() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("ledger", OLD), feed("authority", FIRST)),
              capture(NEXT_MORNING, feed("ledger", OLD), feed("authority", FIRST)));

      // when
      var state = completeness.stateOf(SOME_DAY, captures, false);

      // then
      assertThat(state)
          .isEqualTo(new NotReady(SOME_DAY, List.of(new FeedGap("authority", START_NOT_REACHED))));
    }
  }

  @Test
  void shouldAllowConfiguredShareOfFeedsExactly() {
    // given
    var lenient = new NewsDayCompleteness(Duration.ofDays(2), new BigDecimal("0.3"));
    var feeds =
        IntStream.range(0, 10)
            .mapToObj(index -> index < 3 ? feed("feed" + index) : feed("feed" + index, OLD))
            .toArray(CapturedFeed[]::new);

    // when
    var state =
        lenient.stateOf(
            SOME_DAY, List.of(capture(MORNING, feeds), capture(NEXT_MORNING, feeds)), true);

    // then
    assertThat(state)
        .isEqualTo(
            new Partial(
                EMPTY_DAY,
                List.of(
                    new FeedGap("feed0", NO_ITEMS_CAPTURED),
                    new FeedGap("feed1", NO_ITEMS_CAPTURED),
                    new FeedGap("feed2", NO_ITEMS_CAPTURED))));
  }

  @Test
  void shouldPlaceDeadlineConfiguredTimeAfterDayEnds() {
    // when
    var deadline = completeness.deadlineOf(SOME_DAY);

    // then
    assertThat(deadline).isEqualTo(DEADLINE);
  }
}
