package com.agentlab.coach.domain.review;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.made;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.missed;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.review.MarkedAnswer.Made;
import com.agentlab.coach.test.fixtures.CourseFixtures;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class MarkedAnswerTest {

  private static final Question QUESTION =
      CourseFixtures.question("q").toBuilder().keyPoints(List.of("One", "Two")).build();
  private static final String ANSWER = "First this, then that.";

  @ParameterizedTest
  @CsvSource({
    "1, 0, false, GOOD",
    "1, 0, true, HARD",
    "0, 1, false, AGAIN",
    "2, 0, false, GOOD",
    "1, 1, false, HARD",
    "1, 1, true, HARD",
    "0, 2, false, AGAIN",
    "2, 1, false, HARD",
    "1, 2, false, AGAIN",
    "1, 2, true, AGAIN"
  })
  void shouldRateByTheKeyPointsAndTheHint(int made, int missed, boolean withHint, Rating expected) {
    // given
    var makes = IntStream.range(0, made).mapToObj(point -> new Made("M" + point, "words")).toList();
    var misses = IntStream.range(0, missed).mapToObj(point -> "L" + point).toList();
    var answer = new MarkedAnswer(makes, misses);

    // when
    var rating = answer.rating(withHint);

    // then
    assertThat(rating).isEqualTo(expected);
  }

  @Test
  void shouldNameTheKeyPointsInTheOrderOfTheQuestionWithTheLearnersWords() {
    // when
    var answer =
        MarkedAnswer.of(QUESTION, ANSWER, List.of(made(2, "THAT"), made(1, "first  this")));

    // then
    assertThat(answer)
        .isEqualTo(
            new MarkedAnswer(
                List.of(new Made("One", "First this"), new Made("Two", "that")), List.of()));
  }

  @Test
  void shouldNameTheKeyPointsThatAreMissed() {
    // when
    var answer = MarkedAnswer.of(QUESTION, ANSWER, List.of(missed(2), missed(1)));

    // then
    assertThat(answer).isEqualTo(new MarkedAnswer(List.of(), List.of("One", "Two")));
  }

  static Stream<Arguments> marks() {
    var count = "give exactly one mark for each key point from 1 to 2";
    var words =
        "the words for key point %d are not in the answer; copy them from it, or say that the key"
            + " point is not made";
    return Stream.of(
        Arguments.of(List.of(made(1, "this"), missed(2)), List.of()),
        Arguments.of(List.of(made(1, "this")), List.of(count)),
        Arguments.of(List.of(made(1, "this"), made(1, "that")), List.of(count)),
        Arguments.of(List.of(missed(1), missed(2), missed(3)), List.of(count)),
        Arguments.of(
            List.of(made(1, "something else"), made(2, "")),
            List.of(words.formatted(1), words.formatted(2))));
  }

  @ParameterizedTest
  @MethodSource("marks")
  void shouldAcceptOneMarkPerKeyPointWithWordsOfTheAnswer(
      List<KeyPointMark> marks, List<String> expected) {
    // when
    var problems = MarkedAnswer.problems(QUESTION, ANSWER, marks);

    // then
    assertThat(problems).isEqualTo(expected);
  }
}
