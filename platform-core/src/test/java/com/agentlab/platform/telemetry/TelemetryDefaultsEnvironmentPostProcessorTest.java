package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class TelemetryDefaultsEnvironmentPostProcessorTest {

  private static final List<String> CONTENT_SWITCHES =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  private final TelemetryDefaultsEnvironmentPostProcessor processor =
      new TelemetryDefaultsEnvironmentPostProcessor();

  @Test
  void shouldAddThePlatformDefaultsBelowTheAgentsOwnSettings() {
    // given
    var environment = agentEnvironment(Map.of("management.tracing.sampling.probability", "0.5"));

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());

    // then
    assertThat(environment.getPropertySources().stream().toList().getLast().getName())
        .isEqualTo(TelemetryDefaultsEnvironmentPostProcessor.SOURCE);
    assertThat(environment.getProperty("management.tracing.sampling.probability")).isEqualTo("0.5");
    assertThat(environment.getProperty("management.metrics.tags.agent")).isEqualTo("test-agent");
    assertThat(environment.getProperty("management.tracing.export.otlp.enabled"))
        .isEqualTo("false");
  }

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() {
    // given
    var environment = agentEnvironment(Map.of());

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());

    // then
    assertThat(
            CONTENT_SWITCHES.stream()
                .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, ""))))
        .isEqualTo(CONTENT_SWITCHES.stream().collect(Collectors.toMap(key -> key, key -> "false")));
  }

  @Test
  void shouldRunAfterTheAgentsOwnConfigurationIsLoaded() {
    // when
    var order = processor.getOrder();

    // then
    assertThat(order).isGreaterThan(ConfigDataEnvironmentPostProcessor.ORDER);
  }

  private static StandardEnvironment agentEnvironment(Map<String, Object> settings) {
    var environment = new StandardEnvironment();
    var properties = new HashMap<String, Object>(settings);
    properties.put("spring.application.name", "test-agent");
    environment.getPropertySources().addLast(new MapPropertySource("agent", properties));
    return environment;
  }
}
