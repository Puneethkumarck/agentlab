package com.agentlab.platform.model;

import static com.agentlab.platform.CommonFixtures.start;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AgentModelStartupIntegrationTest {

  @Test
  void shouldFailStartupWhenAModelHasNoPrice() {
    // when/then
    assertThatThrownBy(() ->
            start(
                    ModelTestApplication.class,
                    "model-agent",
                    "--agentlab.model.fallback-ids.anthropic=unpriced")
                .close())
        .rootCause()
        .hasMessage("No price for model unpriced; set agentlab.model.prices");
  }

  @Test
  void shouldFailStartupWhenTheProviderHasNoPinnedId() {
    // when/then
    assertThatThrownBy(() ->
            start(ModelTestApplication.class, "model-agent", "--spring.ai.model.chat=ollama")
                .close())
        .rootCause()
        .hasMessage("No pinned model ID for provider ollama; set agentlab.model.ids.ollama");
  }

  @Test
  void shouldLetTheAgentOverrideAModelDefault() {
    // when
    try (var context =
        start(ModelTestApplication.class, "model-agent", "--agentlab.model.max-tokens=1024")) {

      // then
      assertThat(context.getBean(AgentModelProperties.class).maxTokens()).isEqualTo(1024);
    }
  }
}
