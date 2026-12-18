package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class AgentTelemetryStartupIntegrationTest {

  @Test
  void shouldLetTheAgentsOwnConfigurationOverrideADefault() {
    // when
    try (var context = start("override-agent")) {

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
    assertThatThrownBy(() -> start("nameless-agent").close())
        .rootCause()
        .hasMessageContaining("spring.application.name");
  }

  private static ConfigurableApplicationContext start(String config) {
    return new SpringApplicationBuilder(TelemetryTestApplication.class)
        .web(WebApplicationType.NONE)
        .run("--spring.config.name=" + config);
  }
}
