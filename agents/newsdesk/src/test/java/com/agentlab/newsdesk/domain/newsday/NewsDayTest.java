package com.agentlab.newsdesk.domain.newsday;

import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.DAY_BEFORE_EVENING;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.EVENING;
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

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NewsDayTest {

  private static final Instant MIDNIGHT = Instant.parse("2026-05-12T00:00:00Z");
  private static final Instant NEXT_MIDNIGHT = Instant.parse("2026-05-13T00:00:00Z");

  @Test
  void shouldHoldNoItemsWhenThereAreNoCaptures() {
    // when
    var day = NewsDay.from(SOME_DAY, List.of());

    // then
    assertThat(day).isEqualTo(new NewsDay(SOME_DAY, List.of()));
  }

  @Test
  void shouldHoldItemsPublishedFromMidnightUpToNextMidnight() {
    // given
    var captures =
        List.of(
            capture(
                NEXT_MORNING,
                feed(
                    "ledger",
                    dated("next", "Next", NEXT_MIDNIGHT),
                    dated("last", "Last", NEXT_MIDNIGHT.minusSeconds(1)),
                    dated("first", "First", MIDNIGHT),
                    dated("before", "Before", MIDNIGHT.minusSeconds(1)))));

    // when
    var day = NewsDay.from(SOME_DAY, captures);

    // then
    assertThat(day.items())
        .containsExactly(
            datedItem(1, "ledger", "first", "First", MIDNIGHT, NEXT_MORNING),
            datedItem(2, "ledger", "last", "Last", NEXT_MIDNIGHT.minusSeconds(1), NEXT_MORNING));
  }

  @Nested
  class UndatedItemTests {

    @Test
    void shouldCountUndatedItemOnDayOfItsFirstCapture() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", undated("old", "Old"))),
              capture(NOON, feed("authority", undated("new", "New"), undated("old", "Old"))),
              capture(
                  NEXT_MORNING,
                  feed("authority", undated("later", "Later"), undated("new", "New"))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items()).containsExactly(undatedItem(1, "authority", "new", "New", NOON));
    }

    @Test
    void shouldNotCountUndatedItemAgainOnLaterDay() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", undated("old", "Old"))),
              capture(NOON, feed("authority", undated("new", "New"))),
              capture(NEXT_MORNING, feed("authority", undated("new", "New"))));

      // when
      var day = NewsDay.from(SOME_DAY.plusDays(1), captures);

      // then
      assertThat(day.items()).isEmpty();
    }

    @Test
    void shouldDropUndatedItemOfFirstCaptureThatHeldItems() {
      // given
      var captures =
          List.of(
              capture(MORNING, feed("authority")),
              capture(NOON, feed("authority", undated("old", "Old"))),
              capture(EVENING, feed("authority", undated("old", "Old"))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items()).isEmpty();
    }

    @Test
    void shouldIgnoreUndatedCopyOfItemAlreadyCapturedWithDate() {
      // given
      var captures =
          List.of(
              capture(
                  DAY_BEFORE_EVENING, feed("ledger", dated("x", "X", MIDNIGHT.minusSeconds(60)))),
              capture(NOON, feed("ledger", undated("x", "X"))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items()).isEmpty();
    }
  }

  @Nested
  class DuplicateTests {

    @Test
    void shouldKeepEarliestCopyWhateverOrderCapturesComeIn() {
      // given
      var captures =
          List.of(
              capture(EVENING, feed("ledger", dated("x", "Edited", NOON.minusSeconds(30)))),
              capture(NOON, feed("ledger", dated("x", "Original", NOON.minusSeconds(60)))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items())
          .containsExactly(datedItem(1, "ledger", "x", "Original", NOON.minusSeconds(60), NOON));
    }

    @Test
    void shouldKeepCopyOfFirstFeedByNameWhenCaptureIsTheSame() {
      // given
      var captures =
          List.of(
              capture(
                  NOON,
                  feed("tollgate-topic", dated("x", "Topic", MORNING)),
                  feed("tollgate", dated("x", "Main", MORNING), dated("x", "Again", MORNING))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items()).containsExactly(datedItem(1, "tollgate", "x", "Main", MORNING, NOON));
    }

    @Test
    void shouldAllowSameLinkOnAnotherDay() {
      // given
      var captures =
          List.of(
              capture(
                  DAY_BEFORE_EVENING,
                  feed("ledger", dated("roundup", "Monday", DAY_BEFORE_EVENING))),
              capture(EVENING, feed("ledger", dated("roundup", "Tuesday", NOON))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items())
          .containsExactly(datedItem(1, "ledger", "roundup", "Tuesday", NOON, EVENING));
    }
  }

  @Nested
  class OrderTests {

    @Test
    void shouldOrderByPublishTimeThenFeedThenLink() {
      // given
      var captures =
          List.of(
              capture(
                  EVENING,
                  feed("tollgate", dated("a", "A", NOON)),
                  feed(
                      "ledger",
                      dated("c", "C", NOON),
                      dated("b", "B", NOON),
                      dated("z", "Z", MORNING))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items())
          .containsExactly(
              datedItem(1, "ledger", "z", "Z", MORNING, EVENING),
              datedItem(2, "ledger", "b", "B", NOON, EVENING),
              datedItem(3, "ledger", "c", "C", NOON, EVENING),
              datedItem(4, "tollgate", "a", "A", NOON, EVENING));
    }

    @Test
    void shouldPlaceUndatedItemAtItsFirstCaptureTime() {
      // given
      var captures =
          List.of(
              capture(DAY_BEFORE_EVENING, feed("authority", undated("old", "Old"))),
              capture(NOON, feed("authority", undated("new", "New"))),
              capture(
                  EVENING,
                  feed(
                      "ledger",
                      dated("after", "After", NOON.plusSeconds(3600)),
                      dated("before", "Before", NOON.minusSeconds(3600)))));

      // when
      var day = NewsDay.from(SOME_DAY, captures);

      // then
      assertThat(day.items())
          .containsExactly(
              datedItem(1, "ledger", "before", "Before", NOON.minusSeconds(3600), EVENING),
              undatedItem(2, "authority", "new", "New", NOON),
              datedItem(3, "ledger", "after", "After", NOON.plusSeconds(3600), EVENING));
    }
  }
}
