package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class TelemetryDefaultsEnvironmentPostProcessorTest {

  private final TelemetryDefaultsEnvironmentPostProcessor processor =
      new TelemetryDefaultsEnvironmentPostProcessor();

  @Test
  void shouldAddThePlatformDefaultsBelowEveryOtherSource() {
    // given
    var environment = new StandardEnvironment();
    environment
        .getPropertySources()
        .addLast(
            new MapPropertySource(
                "agent",
                Map.of(
                    "spring.application.name", "test-agent",
                    "management.tracing.sampling.probability", "0.5")));

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());

    // then
    assertThat(environment.getPropertySources().stream().toList().getLast().getName())
        .isEqualTo(TelemetryDefaultsEnvironmentPostProcessor.SOURCE);
    assertThat(environment.getProperty("management.tracing.sampling.probability")).isEqualTo("0.5");
    assertThat(environment.getProperty("management.metrics.tags.agent")).isEqualTo("test-agent");
    assertThat(environment.getProperty("spring.ai.chat.observations.log-prompt"))
        .isEqualTo("false");
    assertThat(environment.getProperty("management.tracing.export.otlp.enabled"))
        .isEqualTo("false");
  }

  @Test
  void shouldRunAfterTheAgentsOwnConfigurationIsLoaded() {
    // then
    assertThat(processor.getOrder()).isGreaterThan(ConfigDataEnvironmentPostProcessor.ORDER);
  }
}
