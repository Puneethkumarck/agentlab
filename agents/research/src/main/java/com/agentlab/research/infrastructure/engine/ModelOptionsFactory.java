package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.application.config.ResearchProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.stereotype.Component;

@Component
public class ModelOptionsFactory {

  private static final String ANTHROPIC = "anthropic";

  private final ResearchProperties.Model model;
  private final String modelId;

  public ModelOptionsFactory(ResearchProperties properties) {
    this.model = properties.model();
    this.modelId = model.pinnedId();
  }

  public ChatOptions.Builder<?> forResearch() {
    if (ANTHROPIC.equals(model.providerKey())) {
      return AnthropicChatOptions.builder()
          .model(modelId)
          .maxTokens(model.maxTokens())
          .effort(OutputConfig.Effort.of(model.effort()))
          .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()));
    }
    return ToolCallingChatOptions.builder().model(modelId).maxTokens(model.maxTokens());
  }
}
