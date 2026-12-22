package com.agentlab.coach.domain.mastery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.agentlab.coach.domain.review.Rating;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class KnowledgeTracingTest {

  static Stream<Arguments> workedOutByHand() {
    return Stream.of(
        Arguments.of(List.of(), 0.2),
        Arguments.of(List.of(Rating.GOOD), 0.738462),
        Arguments.of(List.of(Rating.GOOD, Rating.GOOD), 0.967817),
        Arguments.of(List.of(Rating.GOOD, Rating.GOOD, Rating.AGAIN), 0.804211),
        Arguments.of(List.of(Rating.GOOD, Rating.GOOD, Rating.GOOD, Rating.AGAIN), 0.976648),
        Arguments.of(List.of(Rating.AGAIN), 0.172973),
        Arguments.of(List.of(Rating.HARD), 0.172973),
        Arguments.of(List.of(Rating.GOOD, Rating.AGAIN), 0.352985),
        Arguments.of(List.of(Rating.GOOD, Rating.AGAIN, Rating.GOOD), 0.856177));
  }

  @ParameterizedTest
  @MethodSource("workedOutByHand")
  void shouldGiveTheProbabilityThatWasWorkedOutByHand(List<Rating> ratings, double expected) {
    // when
    var mastery = KnowledgeTracing.mastery(ratings);

    // then
    assertThat(mastery).isCloseTo(expected, within(0.000001));
  }
}
