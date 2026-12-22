package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GradedAnswersTest {

  @Test
  void shouldNameEveryAnswerThatDoesNotFitTheCourse() {
    // given
    var answers =
        new GradedAnswers(
            List.of(
                new GradedAnswer("wind-sign", "Leaves", List.of("Leaves move all the time")),
                new GradedAnswer("wind-sign", "Leaves", List.of("With your back to the wind")),
                new GradedAnswer("wind-steady", "So", null),
                new GradedAnswer("knots", "So", List.of())));

    // when
    var problems = answers.problemsWith(kiteCourse());

    // then
    assertThat(problems)
        .containsExactly(
            "there are two answers to wind-sign",
            "wind-sign has no key point \"With your back to the wind\"",
            "an answer to wind-steady has no text or no makes",
            "the course has no question knots");
  }

  @ParameterizedTest
  @CsvSource({
    "3,3,false,GOOD",
    "3,3,true,HARD",
    "2,3,false,HARD",
    "2,3,true,HARD",
    "1,3,false,AGAIN",
    "1,2,false,HARD",
    "0,1,false,AGAIN",
    "1,1,false,GOOD"
  })
  void shouldRateFromKeyPointsAndHint(int made, int all, boolean hint, Rating expected) {
    // when
    var rating = Rating.of(made, all, hint);

    // then
    assertThat(rating).isEqualTo(expected);
  }
}
