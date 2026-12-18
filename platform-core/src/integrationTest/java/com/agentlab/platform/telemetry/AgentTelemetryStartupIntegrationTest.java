package com.agentlab.platform.telemetry;

import static com.agentlab.platform.CommonFixtures.start;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AgentTelemetryStartupIntegrationTest {

  @Test
  void shouldLetTheAgentsOwnConfigurationOverrideADefault() {
    // when
    try (var context = start(TelemetryTestApplication.class, "override-agent")) {

      // then
      assertThat(
              context
                  .getEnvironment()
                  .getProperty("management.tracing.sampling.probability", Double.class))
          .isEqualTo(0.5);
      assertThat(context.getEnvironment().getProperty("management.metrics.tags.agent"))
          .isEqualTo("override-agent");
    }
  }

  @Test
  void shouldFailStartupWithoutAnApplicationName() {
    // when/then
    assertThatThrownBy(() -> start(TelemetryTestApplication.class, "nameless-agent").close())
        .rootCause()
        .hasMessageContaining("spring.application.name");
  }
}
