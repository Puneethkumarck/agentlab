package com.agentlab.coach.domain.course;

import static com.agentlab.coach.test.fixtures.CourseFixtures.concept;
import static com.agentlab.coach.test.fixtures.CourseFixtures.question;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.domain.exceptions.ConceptNotFoundException;
import com.agentlab.coach.domain.exceptions.CourseMalformedException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CourseTest {

  @Test
  void shouldFindAConceptByItsId() {
    // given
    var course = new Course("Kites", List.of(concept("wind"), concept("launch", "wind")));

    // when
    var found = course.concept("launch");

    // then
    assertThat(found).isEqualTo(concept("launch", "wind"));
  }

  @Test
  void shouldRefuseAConceptItDoesNotHave() {
    // given
    var course = new Course("Kites", List.of(concept("wind")));

    // when
    var thrown = catchThrowable(() -> course.concept("sails"));

    // then
    assertThat(thrown)
        .isInstanceOf(ConceptNotFoundException.class)
        .hasMessage("The course has no concept sails");
  }

  @Test
  void shouldAcceptAConceptThatIsNeededOnTwoPaths() {
    // given
    var concepts =
        List.of(concept("d", "b", "c"), concept("b", "a"), concept("c", "a"), concept("a"));

    // when
    var course = new Course("Kites", concepts);

    // then
    assertThat(course.concepts()).isEqualTo(concepts);
  }

  @Test
  void shouldRefuseTwoConceptsWithOneId() {
    // when
    var thrown =
        catchThrowable(() -> new Course("Kites", List.of(concept("wind"), concept("wind"))));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Two concepts have the ID wind");
  }

  @Test
  void shouldRefuseTwoQuestionsOfDifferentConceptsWithOneId() {
    // given
    var wind = concept("wind").toBuilder().questions(List.of(question("why"))).build();
    var launch = concept("launch").toBuilder().questions(List.of(question("why"))).build();

    // when
    var thrown = catchThrowable(() -> new Course("Kites", List.of(wind, launch)));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Two questions have the ID why");
  }

  @Test
  void shouldRefuseAnUnknownPrerequisite() {
    // when
    var thrown = catchThrowable(() -> new Course("Kites", List.of(concept("launch", "wind"))));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The concept launch needs wind, which the course does not have");
  }

  @Test
  void shouldShowTheCircleWithoutTheWayIntoIt() {
    // given
    var concepts =
        List.of(concept("in", "a"), concept("a", "b"), concept("b", "c"), concept("c", "a"));

    // when
    var thrown = catchThrowable(() -> new Course("Kites", concepts));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Concepts need each other in a circle: a -> b -> c -> a");
  }

  @Test
  void shouldRefuseAConceptThatNeedsItself() {
    // when
    var thrown = catchThrowable(() -> new Course("Kites", List.of(concept("wind", "wind"))));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Concepts need each other in a circle: wind -> wind");
  }

  @Test
  void shouldRefuseACourseWithoutConcepts() {
    // when
    var thrown = catchThrowable(() -> new Course("Kites", List.of()));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The course has no concepts");
  }

  @Test
  void shouldRefuseACourseWithoutATitle() {
    // when
    var thrown = catchThrowable(() -> new Course(" ", List.of(concept("wind"))));

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The course has no title");
  }

  @Test
  void shouldRefuseAConceptWithoutQuestions() {
    // when
    var thrown = catchThrowable(() -> concept("wind").toBuilder().questions(List.of()).build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The concept wind has no questions");
  }

  @Test
  void shouldRefuseABlankNote() {
    // when
    var thrown = catchThrowable(() -> concept("wind").toBuilder().note(" ").build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The concept wind has no note");
  }

  @Test
  void shouldRefuseABlankTitle() {
    // when
    var thrown = catchThrowable(() -> concept("wind").toBuilder().title("").build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The concept wind has no title");
  }

  @Test
  void shouldRefuseAQuestionWithoutKeyPoints() {
    // when
    var thrown = catchThrowable(() -> question("why").toBuilder().keyPoints(List.of()).build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The question why has no key points");
  }

  @Test
  void shouldRefuseABlankKeyPoint() {
    // when
    var thrown =
        catchThrowable(() -> question("why").toBuilder().keyPoints(List.of("a", " ")).build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The question why has a blank key point");
  }

  @Test
  void shouldRefuseAQuestionWithoutAHint() {
    // when
    var thrown = catchThrowable(() -> question("why").toBuilder().hint("").build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The question why has no hint");
  }

  @Test
  void shouldRefuseAQuestionWithoutAText() {
    // when
    var thrown = catchThrowable(() -> question("why").toBuilder().text("").build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("The question why has no text");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "Wind", "the wind", "wind/1", "-wind", "wind-", "a--b"})
  void shouldRefuseAnIdThatWouldNotFitAPath(String id) {
    // when
    var thrown = catchThrowable(() -> concept("wind").toBuilder().id(id).build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage(
            "The concept 'Title of wind' has the ID '%s': an ID is lower-case letters and digits, with single hyphens between them"
                .formatted(id));
  }

  @Test
  void shouldNameAQuestionWithoutAnIdByItsText() {
    // when
    var thrown = catchThrowable(() -> question("why").toBuilder().id("").build());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessageStartingWith("The question 'Text of why' has the ID ''");
  }
}
