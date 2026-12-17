package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

class ObservationContentConfigurationTest {

  private static final List<String> KEYS =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() throws Exception {
    // given
    var source =
        new YamlPropertySourceLoader()
            .load("application", new ClassPathResource("application.yml"))
            .getFirst();

    // when
    var settings =
        KEYS.stream()
            .collect(Collectors.toMap(key -> key, key -> String.valueOf(source.getProperty(key))));

    // then
    assertThat(settings)
        .isEqualTo(KEYS.stream().collect(Collectors.toMap(key -> key, key -> "false")));
  }
}
