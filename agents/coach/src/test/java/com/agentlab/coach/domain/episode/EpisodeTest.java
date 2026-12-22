package com.agentlab.coach.domain.episode;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.GUSTS;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.course.Course;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EpisodeTest {

  private static final Course COURSE = kiteCourse();

  static Stream<Arguments> replies() {
    return Stream.of(
        Arguments.of(List.of("wind", "launch"), "h".repeat(500), "n".repeat(500), List.of()),
        Arguments.of(List.of(), "", "Go on.", List.of()),
        Arguments.of(List.of("sail"), "", "Go on.", List.of("the course has no concept sail")),
        Arguments.of(
            List.of("wind", "wind"), "", "Go on.", List.of("concepts names a concept twice")),
        Arguments.of(List.of(), "", " ", List.of("nextStep is blank")),
        Arguments.of(List.of(), "", "Go\0on.", List.of("the episode holds a NUL character")),
        Arguments.of(
            List.of(),
            "h".repeat(501),
            "n".repeat(501),
            List.of(
                "hard has 501 characters; 500 is the most",
                "nextStep has 501 characters; 500 is the most")));
  }

  @ParameterizedTest
  @MethodSource("replies")
  void shouldNameWhatIsWrongWithAnEpisode(
      List<String> concepts, String hard, String nextStep, List<String> expected) {
    // when
    var problems = Episode.problems(COURSE, concepts, hard, nextStep);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @Test
  void shouldBeFoundByItsConceptsAndItsTexts() {
    // given
    var episode = episode(new UUID(0, 1), MONDAY);

    // when
    var text = episode.recallText(COURSE);

    // then
    assertThat(text).isEqualTo("Reading the wind. " + GUSTS + " " + TREES);
  }

  @Test
  void shouldLeaveOutWhatWasNotHard() {
    // given
    var episode = episode(new UUID(0, 1), MONDAY).toBuilder().hard("").build();

    // when
    var text = episode.recallText(COURSE);

    // then
    assertThat(text).isEqualTo("Reading the wind. " + TREES);
  }
}
