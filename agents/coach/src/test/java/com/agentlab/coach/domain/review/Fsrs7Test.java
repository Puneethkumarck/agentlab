package com.agentlab.coach.domain.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.fixtures.ReferenceQuestion;
import com.agentlab.coach.test.fixtures.ReferenceQuestion.ReferenceReview;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class Fsrs7Test {

  @Test
  void shouldHaveAllReferenceSteps() {
    // when
    var steps = ReferenceQuestion.all().mapToInt(question -> question.reviews().size()).sum();

    // then
    assertThat(steps).isEqualTo(288);
  }

  @ParameterizedTest
  @MethodSource("com.agentlab.coach.test.fixtures.ReferenceQuestion#all")
  void shouldFollowTheReferenceOverEveryReviewOfAQuestion(ReferenceQuestion question) {
    // when
    var steps = question.replayed();

    // then
    assertThat(steps)
        .usingRecursiveComparison()
        .withEqualsForType(ReferenceQuestion::isClose, Double.class)
        .withEqualsForFields(ReferenceQuestion::isCloseInterval, "intervalDays")
        .isEqualTo(question.reviews().stream().map(ReferenceReview::step).toList());
  }

  @Test
  void shouldExpectLessTheMoreTimePassed() {
    // given
    var good = Fsrs7.next(null, Rating.GOOD, 0).state();

    // when
    var expected =
        IntStream.range(0, 400).mapToDouble(day -> -Fsrs7.retention(good, day)).toArray();

    // then
    assertThat(expected).isSorted();
  }

  @Test
  void shouldTakeATimeBeforeTheLastReviewAsNone() {
    // given
    var good = Fsrs7.next(null, Rating.GOOD, 0).state();

    // when
    var step = Fsrs7.next(good, Rating.GOOD, -3);

    // then
    assertThat(step).isEqualTo(Fsrs7.next(good, Rating.GOOD, 0));
  }
}
