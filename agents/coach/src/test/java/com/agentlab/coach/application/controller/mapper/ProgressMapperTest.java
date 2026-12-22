package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.ReviewFixtures.progress;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.ProgressResponse;
import com.agentlab.coach.api.model.ProgressResponse.ConceptProgressResponse;
import com.agentlab.coach.domain.mastery.Progress;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProgressMapperTest {

  private final ProgressMapper mapper = Mappers.getMapper(ProgressMapper.class);

  @Test
  void shouldShowEveryConceptAndTheNumberOfDueQuestions() {
    // given
    var progress = new Progress(List.of(progress("a", 0.5), progress("b", 0.2, "a")));

    // when
    var response = mapper.toResponse(progress);

    // then
    assertThat(response)
        .isEqualTo(
            new ProgressResponse(
                2,
                List.of(
                    new ConceptProgressResponse("a", "Title of a", 0.5, "READY", List.of(), 1),
                    new ConceptProgressResponse(
                        "b", "Title of b", 0.2, "WAITING", List.of("a"), 1))));
  }
}
