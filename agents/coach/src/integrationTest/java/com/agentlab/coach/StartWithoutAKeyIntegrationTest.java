package com.agentlab.coach;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.course.Course;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "spring.ai.anthropic.api-key=")
class StartWithoutAKeyIntegrationTest extends CoachIntegrationTest {

  @Autowired private Course course;
  @Autowired private ApplicationAvailability availability;

  @Test
  void shouldBeReadyWithItsCourse() {
    // when
    var concepts = course.concepts();

    // then
    assertThat(concepts).hasSize(2);
    assertThat(availability.getReadinessState()).isEqualTo(ReadinessState.ACCEPTING_TRAFFIC);
  }
}
