package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.application.config.ResearchProperties;

import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.ToolChoice;
import com.anthropic.models.messages.ToolChoiceAuto;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ModelOptionsFactory {

  private static final String ANTHROPIC = "anthropic";

  private final ResearchProperties properties;

  public ChatOptions.Builder<?> forResearch() {
    var model = properties.model();
    if (ANTHROPIC.equals(model.provider())) {
      return AnthropicChatOptions.builder()
          .model(model.id())
          .maxTokens(model.maxTokens())
          .effort(OutputConfig.Effort.of(model.effort()))
          .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()));
    }
    return ToolCallingChatOptions.builder().model(model.id()).maxTokens(model.maxTokens());
  }
}
