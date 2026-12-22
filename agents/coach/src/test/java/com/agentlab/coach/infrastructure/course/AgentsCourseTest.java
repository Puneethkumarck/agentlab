package com.agentlab.coach.infrastructure.course;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.course.Course;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class AgentsCourseTest {

  private final Course course =
      new CourseFileAdapter(
              new CourseProperties(Path.of("course/course.yaml")),
              Mappers.getMapper(CourseFileMapper.class))
          .read();

  @Test
  void shouldTeachTwelveConcepts() {
    // when
    var concepts = course.concepts();

    // then
    assertThat(concepts).hasSize(12);
  }

  @Test
  void shouldExplainEachConceptInAHundredToThreeHundredWords() {
    // when
    var concepts = course.concepts();

    // then
    assertThat(concepts)
        .allSatisfy(concept ->
            assertThat(concept.note().split("\\s+")).as(concept.id()).hasSizeBetween(100, 300));
  }

  @Test
  void shouldAskTwoOrThreeQuestionsAboutEachConcept() {
    // when
    var concepts = course.concepts();

    // then
    assertThat(concepts)
        .allSatisfy(
            concept -> assertThat(concept.questions()).as(concept.id()).hasSizeBetween(2, 3));
  }

  @Test
  void shouldIntroduceWhatAConceptNeedsBeforeIt() {
    // when
    var ids = course.concepts().stream().map(concept -> concept.id()).toList();

    // then
    assertThat(course.concepts())
        .allSatisfy(concept ->
            assertThat(ids.subList(0, ids.indexOf(concept.id()))).containsAll(concept.needs()));
  }
}
