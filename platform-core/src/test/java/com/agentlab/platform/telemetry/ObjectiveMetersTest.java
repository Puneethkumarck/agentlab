package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class ObjectiveMetersTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Test
  void shouldShowTheObjectivesOfTheAgent() {
    // given
    var objective = new AgentObjectiveProperties(0.9, Duration.ofSeconds(180));

    // when
    new ObjectiveMeters(objective).bindTo(meters);

    // then
    assertThat(meters.get("agentlab.objective.success").gauge().value()).isEqualTo(0.9);
    assertThat(meters.get("agentlab.objective.p95").timeGauge().value(TimeUnit.SECONDS))
        .isEqualTo(180);
  }
}
