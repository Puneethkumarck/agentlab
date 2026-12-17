package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

class ObservationContentConfigurationTest {

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() throws Exception {
    // given
    var source =
        new YamlPropertySourceLoader()
            .load("application", new ClassPathResource("application.yml"))
            .getFirst();

    // when
    var settings =
        Map.of(
            "spring.ai.chat.observations.log-prompt",
            String.valueOf(source.getProperty("spring.ai.chat.observations.log-prompt")),
            "spring.ai.chat.observations.log-completion",
            String.valueOf(source.getProperty("spring.ai.chat.observations.log-completion")),
            "spring.ai.tools.observations.include-content",
            String.valueOf(source.getProperty("spring.ai.tools.observations.include-content")));

    // then
    assertThat(settings)
        .isEqualTo(
            Map.of(
                "spring.ai.chat.observations.log-prompt", "false",
                "spring.ai.chat.observations.log-completion", "false",
                "spring.ai.tools.observations.include-content", "false"));
  }
}
