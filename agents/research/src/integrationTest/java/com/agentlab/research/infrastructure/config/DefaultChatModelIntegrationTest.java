package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;

class DefaultChatModelIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ChatModel chatModel;
  @Autowired private ModelOptionsFactory options;

  @Test
  void shouldUseAnthropicWithPinnedOpusWithoutChatModelSetting() {
    // given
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
    var researchOptions = options.forResearch().build();

    // then
    assertThat(chatModel).isInstanceOf(AnthropicChatModel.class);
    assertThat(researchOptions).usingRecursiveComparison().isEqualTo(expected);
  }
}
