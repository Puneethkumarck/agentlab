package com.agentlab.coach.domain.review;

import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class QuestionReviewsTest {

  @Test
  void shouldAskAgainAfterTenMinutesAtTheEarliest() {
    // given
    var reviews = new QuestionReviews(List.of(review("wind-sign", 1, Rating.AGAIN, Duration.ZERO)));

    // when
    var due = reviews.dueAt();

    // then
    assertThat(due).isEqualTo(MONDAY.plus(Duration.ofMinutes(10)));
  }

  @Test
  void shouldAskAgainAfterAYearAtTheLatest() {
    // given
    var yearly =
        IntStream.rangeClosed(1, 6)
            .mapToObj(
                number -> review("wind-sign", number, Rating.GOOD, Duration.ofDays(365L * number)))
            .toList();

    // when
    var due = new QuestionReviews(yearly).dueAt();

    // then
    assertThat(due).isEqualTo(yearly.getLast().at().plus(Duration.ofDays(365)));
  }

  @Test
  void shouldComputeTheSameFromReviewsInAnyOrder() {
    // given
    var first = review("wind-sign", 1, Rating.GOOD, Duration.ZERO);
    var second = review("wind-sign", 2, Rating.HARD, Duration.ofDays(5));

    // when
    var reviews = new QuestionReviews(List.of(second, first));

    // then
    assertThat(reviews).isEqualTo(new QuestionReviews(List.of(first, second)));
    assertThat(reviews.nextNumber()).isEqualTo(3);
  }

  @Test
  void shouldNotTellWhenAQuestionWithoutAReviewIsDue() {
    // when / then
    assertThatThrownBy(() -> new QuestionReviews(List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A question without a review has no due time");
  }
}
