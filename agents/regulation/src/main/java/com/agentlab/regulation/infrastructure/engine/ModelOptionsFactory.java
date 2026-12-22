package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.model.AgentModelProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ModelOptionsFactory {

  private static final AnthropicCacheOptions WHOLE_CONVERSATION =
      AnthropicCacheOptions.builder()
          .strategy(AnthropicCacheStrategy.CONVERSATION_HISTORY)
          .cacheToolResults(true)
          .build();

  private static final AnthropicCacheOptions STABLE_PREFIX =
      AnthropicCacheOptions.builder().strategy(AnthropicCacheStrategy.SYSTEM_ONLY).build();

  private final AgentModelProperties model;

  String modelId() {
    return model.pinnedId();
  }

  String fallbackId() {
    return model.fallbackId();
  }

  AnthropicChatOptions.Builder forAnswers() {
    return options()
        .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
        .cacheOptions(WHOLE_CONVERSATION);
  }

  public AnthropicChatOptions forOneSearch() {
    return options().cacheOptions(STABLE_PREFIX).build();
  }

  private AnthropicChatOptions.Builder options() {
    return AnthropicChatOptions.builder()
        .model(modelId())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()));
  }
}
