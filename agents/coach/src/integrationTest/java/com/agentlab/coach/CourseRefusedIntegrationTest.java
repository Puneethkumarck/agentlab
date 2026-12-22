package com.agentlab.coach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.domain.exceptions.CourseMalformedException;
import com.agentlab.platform.test.postgres.SharedPostgres;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

class CourseRefusedIntegrationTest {

  @Test
  void shouldNotStartWithACourseThatContradictsItself() {
    // given
    var database =
        SharedPostgres.newDatabase().settings().entrySet().stream()
            .map(setting -> "--" + setting.getKey() + "=" + setting.getValue());
    var settings =
        Stream.concat(
                database, Stream.of("--coach.course.file=src/testFixtures/course/circle.yaml"))
            .toArray(String[]::new);

    // when
    var thrown =
        catchThrowable(() ->
            new SpringApplicationBuilder(CoachApplication.class)
                .web(WebApplicationType.NONE)
                .run(settings));

    // then
    assertThat(thrown)
        .rootCause()
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Concepts need each other in a circle: wind -> launch -> wind");
  }
}
