package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.research.application.config.ResearchProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class ModelOptionsFactoryTest {

  private static final Map<String, String> PINNED_IDS =
      Map.of("anthropic", "claude-opus-5-5", "ollama", "qwen3:8b");

  @Test
  void shouldSetPinnedModelMaxTokensEffortAutoToolChoiceAndPrefixCachingForAnthropic() {
    // given
    var factory = new ModelOptionsFactory(properties("anthropic"));
    var expected =
        AnthropicChatOptions.builder()
            .model("claude-opus-5-5")
            .maxTokens(8192)
            .effort(OutputConfig.Effort.MEDIUM)
            .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
            .cacheOptions(
                AnthropicCacheOptions.builder()
                    .strategy(AnthropicCacheStrategy.SYSTEM_AND_TOOLS)
                    .build())
            .build();

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void shouldTreatProviderNameCaseInsensitively() {
    // given
    var factory = new ModelOptionsFactory(properties("Anthropic"));

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).isInstanceOf(AnthropicChatOptions.class);
  }

  @Test
  void shouldSetProvidersOwnPinnedModelForOtherProviders() {
    // given
    var factory = new ModelOptionsFactory(properties("ollama"));
    var expected = ToolCallingChatOptions.builder().model("qwen3:8b").maxTokens(8192).build();

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void shouldFailAtStartupWhenProviderHasNoPinnedModel() {
    // when/then
    assertThatThrownBy(() -> new ModelOptionsFactory(properties("openai")))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No pinned model ID for provider openai; set research.model.ids.openai");
  }

  private static ResearchProperties properties(String provider) {
    return new ResearchProperties(
        new ResearchProperties.Model(
            provider, PINNED_IDS, PINNED_IDS, 8192, "medium", null, null, null),
        new ResearchProperties.Prompt("v1", "v1"),
        new ResearchProperties.Tools(8000),
        new ResearchProperties.Run(10, 60_000, Duration.ofMinutes(2)),
        ResearchProperties.Loop.FRAMEWORK,
        null);
  }
}
