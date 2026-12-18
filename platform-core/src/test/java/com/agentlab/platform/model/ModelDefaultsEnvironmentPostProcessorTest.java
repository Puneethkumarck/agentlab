package com.agentlab.platform.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class ModelDefaultsEnvironmentPostProcessorTest {

  private final ModelDefaultsEnvironmentPostProcessor processor =
      new ModelDefaultsEnvironmentPostProcessor();

  @Test
  void shouldAddModelDefaultsBelowTheAgentsOwnSettings() {
    // given
    var environment = agentEnvironment(Map.of("spring.ai.model.chat", "ollama"));

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());

    // then
    assertThat(environment.getPropertySources().stream().toList().getLast().getName())
        .isEqualTo(ModelDefaultsEnvironmentPostProcessor.SOURCE);
    assertThat(environment.getProperty("spring.ai.model.chat")).isEqualTo("ollama");
    assertThat(environment.getProperty("agentlab.model.provider")).isEqualTo("ollama");
  }

  @Test
  void shouldSelectAnthropicAndSwitchOffUnusedModelTypesAndSdkRetries() {
    // given
    var environment = agentEnvironment(Map.of());
    var expected =
        Map.of(
            "spring.ai.model.chat", "anthropic",
            "spring.ai.model.embedding", "none",
            "spring.ai.model.decision", "none",
            "spring.ai.model.image", "none",
            "spring.ai.model.moderation", "none",
            "spring.ai.model.audio.speech", "none",
            "spring.ai.model.audio.transcription", "none",
            "spring.ai.anthropic.max-retries", "0",
            "spring.ai.openai.max-retries", "0",
            "spring.ai.retry.max-attempts", "0");

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());

    // then
    assertThat(
            expected.keySet().stream()
                .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, ""))))
        .isEqualTo(expected);
    assertThat(environment.getProperty("spring.ai.retry.on-http-codes")).isEqualTo("429");
    assertThat(environment.getProperty("agentlab.model.provider")).isEqualTo("anthropic");
  }

  @Test
  void shouldMatchTheDefaultsOfAgentModelProperties() {
    // given
    var environment = agentEnvironment(Map.of());
    var expected = new AgentModelProperties("anthropic", null, null, null, null, null, null, null);

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());
    var bound = Binder.get(environment).bind("agentlab.model", AgentModelProperties.class).get();

    // then
    assertThat(bound).isEqualTo(expected);
  }

  @Test
  void shouldKeepTheOtherRetrySettingsWhenTheAgentOverridesOne() {
    // given
    var environment = agentEnvironment(Map.of("agentlab.model.retry.delay", "1ms"));

    // when
    processor.postProcessEnvironment(environment, new SpringApplication());
    var bound = Binder.get(environment).bind("agentlab.model", AgentModelProperties.class).get();

    // then
    assertThat(bound.retry())
        .isEqualTo(
            new AgentModelProperties.Retry(3, Duration.ofMillis(1), 2.0, Duration.ofSeconds(5)));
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
    environment.getPropertySources().addLast(new MapPropertySource("agent", Map.copyOf(settings)));
    environment
        .getPropertySources()
        .remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
    return environment;
  }
}
