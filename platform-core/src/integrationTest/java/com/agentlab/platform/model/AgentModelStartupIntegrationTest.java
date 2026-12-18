package com.agentlab.platform.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class AgentModelStartupIntegrationTest {

  @Test
  void shouldFailStartupWhenAModelHasNoPrice() {
    // when/then
    assertThatThrownBy(
            () -> start("model-agent", "--agentlab.model.fallback-ids.anthropic=unpriced").close())
        .rootCause()
        .hasMessage("No price for model unpriced; set agentlab.model.prices");
  }

  @Test
  void shouldFailStartupWhenTheProviderHasNoPinnedId() {
    // when/then
    assertThatThrownBy(() -> start("model-agent", "--spring.ai.model.chat=ollama").close())
        .rootCause()
        .hasMessage("No pinned model ID for provider ollama; set agentlab.model.ids.ollama");
  }

  @Test
  void shouldLetTheAgentOverrideAModelDefault() {
    // when
    try (var context = start("model-agent", "--agentlab.model.max-tokens=1024")) {

      // then
      assertThat(context.getBean(AgentModelProperties.class).maxTokens()).isEqualTo(1024);
    }
  }

  private static ConfigurableApplicationContext start(String config, String... args) {
    var arguments = new String[args.length + 1];
    arguments[0] = "--spring.config.name=" + config;
    System.arraycopy(args, 0, arguments, 1, args.length);
    return new SpringApplicationBuilder(ModelTestApplication.class)
        .web(WebApplicationType.NONE)
        .run(arguments);
  }
}
