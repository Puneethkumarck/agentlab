package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.model.AgentModelProperties;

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

  private static final AnthropicCacheOptions WHOLE_CONVERSATION =
      AnthropicCacheOptions.builder()
          .strategy(AnthropicCacheStrategy.CONVERSATION_HISTORY)
          .cacheToolResults(true)
          .build();

  private final AgentModelProperties model;
  private final String modelId;

  public ModelOptionsFactory(AgentModelProperties model) {
    this.model = model;
    this.modelId = model.pinnedId();
  }

  public String modelId() {
    return modelId;
  }

  public ToolCallingChatOptions.Builder<?> forResearch() {
    if (ANTHROPIC.equals(model.providerKey())) {
      return AnthropicChatOptions.builder()
          .model(modelId)
          .maxTokens(model.maxTokens())
          .effort(OutputConfig.Effort.of(model.effort()))
          .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
          .cacheOptions(WHOLE_CONVERSATION);
    }
    return ToolCallingChatOptions.builder().model(modelId).maxTokens(model.maxTokens());
  }
}
