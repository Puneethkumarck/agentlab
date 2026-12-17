package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.application.config.ResearchProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class ModelOptionsFactoryTest {

  @Test
  void shouldSetModelMaxTokensEffortAndAutoToolChoiceForAnthropic() {
    // given
    var factory = new ModelOptionsFactory(properties("anthropic", "claude-opus-5-5"));

    // when
    var options = (AnthropicChatOptions) factory.forResearch().build();

    // then
    assertThat(options.getModel()).isEqualTo("claude-opus-5-5");
    assertThat(options.getMaxTokens()).isEqualTo(8192);
    assertThat(options.getOutputConfig().effort()).contains(OutputConfig.Effort.MEDIUM);
    assertThat(options.getToolChoice())
        .isEqualTo(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()));
  }

  @Test
  void shouldSetModelAndMaxTokensForOtherProviders() {
    // given
    var factory = new ModelOptionsFactory(properties("ollama", "qwen3"));

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).isInstanceOf(ToolCallingChatOptions.class);
    assertThat(options.getModel()).isEqualTo("qwen3");
    assertThat(options.getMaxTokens()).isEqualTo(8192);
  }

  private static ResearchProperties properties(String provider, String model) {
    return new ResearchProperties(
        new ResearchProperties.Model(provider, model, 8192, "medium"),
        new ResearchProperties.Prompt("v1", "v1"),
        new ResearchProperties.Frankfurter("http://unused", Duration.ofSeconds(1)));
  }
}
