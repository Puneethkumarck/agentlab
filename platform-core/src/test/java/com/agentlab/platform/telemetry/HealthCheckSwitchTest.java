package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class HealthCheckSwitchTest {

  private final WebApplicationContextRunner agent =
      new WebApplicationContextRunner()
          .withUserConfiguration(AgentTelemetryAutoConfiguration.WebRequests.class);

  private final AtomicInteger found = new AtomicInteger(-1);

  @Test
  void shouldLeaveHealthChecksOutByDefault() {
    // when
    agent.run(
        context -> found.set(context.getBeansOfType(HealthCheckObservationPredicate.class).size()));

    // then
    assertThat(found).hasValue(1);
  }

  @Test
  void shouldObserveHealthChecksWhenTheAgentAsksForIt() {
    // when
    agent
        .withPropertyValues("agentlab.telemetry.health-checks=true")
        .run(context ->
            found.set(context.getBeansOfType(HealthCheckObservationPredicate.class).size()));

    // then
    assertThat(found).hasValue(0);
  }

  @Test
  void shouldStartWithoutAWebServer() {
    // when
    new ApplicationContextRunner()
        .withUserConfiguration(AgentTelemetryAutoConfiguration.WebRequests.class)
        .run(context ->
            found.set(context.getBeansOfType(HealthCheckObservationPredicate.class).size()));

    // then
    assertThat(found).hasValue(0);
  }
}
