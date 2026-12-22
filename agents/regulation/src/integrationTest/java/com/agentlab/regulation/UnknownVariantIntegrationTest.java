package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.test.postgres.SharedPostgres;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

class UnknownVariantIntegrationTest {

  @Test
  void shouldNotStartWithAVariantThatDoesNotExist() {
    // given
    var settings =
        Stream.concat(
                Stream.of(SharedPostgres.newDatabase().arguments()),
                Stream.of(
                    "--regulation.variant=vector",
                    "--regulation.corpus.directory=src/testFixtures/corpus"))
            .toArray(String[]::new);

    // when
    var thrown =
        catchThrowable(() ->
            new SpringApplicationBuilder(RegulationApplication.class)
                .web(WebApplicationType.NONE)
                .run(settings));

    // then
    assertThat(thrown).rootCause().hasMessageContaining("vector");
  }
}
