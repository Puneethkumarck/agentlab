package com.agentlab.newsdesk.domain.digest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ReviewTest {

  static Stream<Arguments> reviews() {
    return Stream.of(
        arguments(new Review(10, List.of()), List.of()),
        arguments(new Review(1, List.of("Drop story 1.")), List.of()),
        arguments(new Review(9, List.of()), List.of("a score below 10 needs at least one change")),
        arguments(new Review(4, List.of(" ")), List.of("a change is blank")),
        arguments(new Review(11, List.of()), List.of("the score is 11; it goes from 1 to 10")),
        arguments(
            new Review(0, List.of()),
            List.of(
                "the score is 0; it goes from 1 to 10",
                "a score below 10 needs at least one change")));
  }

  @ParameterizedTest
  @MethodSource("reviews")
  void shouldNameTheRulesAReviewBreaks(Review review, List<String> expected) {
    // when
    var problems = review.problems();

    // then
    assertThat(problems).isEqualTo(expected);
  }
}
