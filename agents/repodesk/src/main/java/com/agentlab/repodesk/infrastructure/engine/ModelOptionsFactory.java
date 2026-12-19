package com.agentlab.repodesk.infrastructure.engine;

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

  private static final AnthropicCacheOptions STABLE_PREFIX =
      AnthropicCacheOptions.builder().strategy(AnthropicCacheStrategy.SYSTEM_AND_TOOLS).build();

  private final AgentModelProperties model;

  String modelId() {
    return model.pinnedId();
  }

  AnthropicChatOptions.Builder forAnswers() {
    return AnthropicChatOptions.builder()
        .model(modelId())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()))
        .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
        .cacheOptions(STABLE_PREFIX);
  }
}
