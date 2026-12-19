package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.platform.model.AgentModelProperties;

import com.anthropic.models.messages.OutputConfig;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StageOptionsFactory {

  private static final AnthropicCacheOptions STABLE_PREFIX =
      AnthropicCacheOptions.builder().strategy(AnthropicCacheStrategy.SYSTEM_ONLY).build();

  private final AgentModelProperties model;

  public String modelId() {
    return model.pinnedId();
  }

  public AnthropicChatOptions forStages() {
    return AnthropicChatOptions.builder()
        .model(model.pinnedId())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()))
        .cacheOptions(STABLE_PREFIX)
        .build();
  }
}
