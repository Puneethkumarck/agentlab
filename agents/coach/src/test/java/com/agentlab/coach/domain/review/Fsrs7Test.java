package com.agentlab.coach.domain.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.agentlab.coach.test.fixtures.ReferenceCard;

import java.util.stream.IntStream;

import org.assertj.core.data.Percentage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class Fsrs7Test {

  private static final Percentage TOLERANCE = Percentage.withPercentage(0.1);

  private static final double ONE_SECOND = 1.0 / 86_400;

  @Test
  void shouldHaveAtLeastTwoHundredReferenceSteps() {
    // when
    var steps = ReferenceCard.all().mapToInt(card -> card.reviews().size()).sum();

    // then
    assertThat(steps).isEqualTo(288);
  }

  @ParameterizedTest
  @MethodSource("com.agentlab.coach.test.fixtures.ReferenceCard#all")
  void shouldFollowTheReferenceOverEveryReviewOfACard(ReferenceCard card) {
    // when
    var steps = card.replayed();

    // then
    assertThat(steps)
        .zipSatisfy(
            card.reviews(),
            (step, reference) -> {
              var expected = reference.step();
              var ofInterval = Math.max(expected.intervalDays() * 0.001, ONE_SECOND);
              assertThat(step.state().stability())
                  .isCloseTo(expected.state().stability(), TOLERANCE);
              assertThat(step.state().fastStability())
                  .isCloseTo(expected.state().fastStability(), TOLERANCE);
              assertThat(step.state().difficulty())
                  .isCloseTo(expected.state().difficulty(), TOLERANCE);
              assertThat(step.intervalDays())
                  .isCloseTo(expected.intervalDays(), within(ofInterval));
            });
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
