package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

class ObservationConfigurationIntegrationTest extends ResearchIntegrationTest {

  private static final List<String> CONTENT_SWITCHES =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  @Autowired private Environment environment;

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() {
    // when
    var settings =
        CONTENT_SWITCHES.stream()
            .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, "")));

    // then
    assertThat(settings)
        .isEqualTo(CONTENT_SWITCHES.stream().collect(Collectors.toMap(key -> key, key -> "false")));
  }

  @Test
  void shouldKeepEveryRunAndTagMetersWithTheAgentsName() {
    // then
    assertThat(environment.getProperty("management.tracing.sampling.probability", Double.class))
        .isEqualTo(1.0);
    assertThat(environment.getProperty("management.metrics.tags.agent")).isEqualTo("research");
  }
}
