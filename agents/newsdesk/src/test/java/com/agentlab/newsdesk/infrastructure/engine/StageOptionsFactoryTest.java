package com.agentlab.newsdesk.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.model.AgentModelProperties;

import com.anthropic.models.messages.OutputConfig;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;

class StageOptionsFactoryTest {

  @Test
  void shouldCacheOnlyTheSystemPromptOfThePinnedModel() {
    // given
    var model =
        new AgentModelProperties(
            "anthropic",
            Map.of("anthropic", "primary"),
            Map.of("anthropic", "fallback"),
            4096,
            "low",
            null,
            null,
            null,
            null);
    var factory = new StageOptionsFactory(model);

    // when
    var options = factory.forStages();

    // then
    assertThat(options)
        .isEqualTo(
            AnthropicChatOptions.builder()
                .model("primary")
                .maxTokens(4096)
                .effort(OutputConfig.Effort.LOW)
                .cacheOptions(
                    AnthropicCacheOptions.builder()
                        .strategy(AnthropicCacheStrategy.SYSTEM_ONLY)
                        .build())
                .build());
  }
}
