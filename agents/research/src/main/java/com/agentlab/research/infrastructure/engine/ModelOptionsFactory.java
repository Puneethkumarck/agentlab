package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.application.config.ResearchProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.stereotype.Component;

@Component
public class ModelOptionsFactory {

  private static final String ANTHROPIC = "anthropic";

  private static final AnthropicCacheOptions STABLE_PREFIX =
      AnthropicCacheOptions.builder().strategy(AnthropicCacheStrategy.SYSTEM_AND_TOOLS).build();

  private final ResearchProperties.Model model;
  private final String modelId;

  public ModelOptionsFactory(ResearchProperties properties) {
    this.model = properties.model();
    this.modelId = model.pinnedId();
  }

  public ToolCallingChatOptions.Builder<?> forResearch() {
    if (ANTHROPIC.equals(model.providerKey())) {
      return AnthropicChatOptions.builder()
          .model(modelId)
          .maxTokens(model.maxTokens())
          .effort(OutputConfig.Effort.of(model.effort()))
          .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
          .cacheOptions(STABLE_PREFIX);
    }
    return ToolCallingChatOptions.builder().model(modelId).maxTokens(model.maxTokens());
  }
}
