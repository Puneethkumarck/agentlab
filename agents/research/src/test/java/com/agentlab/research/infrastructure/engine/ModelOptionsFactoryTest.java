package com.agentlab.research.infrastructure.engine;

import static com.agentlab.research.test.fixtures.ResearchPropertiesFixtures.modelOn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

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
  void shouldSetPinnedModelMaxTokensEffortAutoToolChoiceAndConversationCachingForAnthropic() {
    // given
    var factory = new ModelOptionsFactory(modelOn("anthropic", PINNED_IDS));
    var expected =
        AnthropicChatOptions.builder()
            .model("claude-opus-5-5")
            .maxTokens(8192)
            .effort(OutputConfig.Effort.MEDIUM)
            .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
            .cacheOptions(
                AnthropicCacheOptions.builder()
                    .strategy(AnthropicCacheStrategy.CONVERSATION_HISTORY)
                    .cacheToolResults(true)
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
    var factory = new ModelOptionsFactory(modelOn("Anthropic", PINNED_IDS));

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).isInstanceOf(AnthropicChatOptions.class);
  }

  @Test
  void shouldSetProvidersOwnPinnedModelForOtherProviders() {
    // given
    var factory = new ModelOptionsFactory(modelOn("ollama", PINNED_IDS));
    var expected = ToolCallingChatOptions.builder().model("qwen3:8b").maxTokens(8192).build();

    // when
    var options = factory.forResearch().build();

    // then
    assertThat(options).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void shouldFailAtStartupWhenProviderHasNoPinnedModel() {
    // when/then
    assertThatThrownBy(() -> new ModelOptionsFactory(modelOn("openai", PINNED_IDS)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No pinned model ID for provider openai; set agentlab.model.ids.openai");
  }
}
