package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.CourseFixtures.concept;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.ConceptResponse;
import com.agentlab.coach.api.model.ConceptsResponse;
import com.agentlab.coach.api.model.ConceptsResponse.ConceptSummary;
import com.agentlab.coach.domain.course.Course;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ConceptMapperTest {

  private final ConceptMapper mapper = Mappers.getMapper(ConceptMapper.class);

  @Test
  void shouldListEachConceptWithItsNumberOfQuestions() {
    // given
    var course = new Course("Kites", List.of(concept("wind"), concept("launch", "wind")));
    var expected =
        new ConceptsResponse(
            "Kites",
            List.of(
                new ConceptSummary("wind", "Title of wind", List.of(), 1),
                new ConceptSummary("launch", "Title of launch", List.of("wind"), 1)));

    // when
    var response = mapper.toResponse(course);

    // then
    assertThat(response).isEqualTo(expected);
  }

  @Test
  void shouldGiveAConceptWithItsNote() {
    // given
    var expected =
        new ConceptResponse("launch", "Title of launch", List.of("wind"), "Note of launch");

    // when
    var response = mapper.toResponse(concept("launch", "wind"));

    // then
    assertThat(response).isEqualTo(expected);
  }
}
