package com.agentlab.coach.infrastructure.engine;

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

  private final AgentModelProperties model;

  String modelId() {
    return model.pinnedId();
  }

  public AnthropicChatOptions forSummaries() {
    return pinned().build();
  }

  public AnthropicChatOptions forMarking() {
    return pinned().build();
  }

  public AnthropicChatOptions forEpisodes() {
    return pinned().build();
  }

  public AnthropicChatOptions forMemoryChecks() {
    return pinned().effort(OutputConfig.Effort.LOW).build();
  }

  AnthropicChatOptions.Builder forAnswers() {
    return pinned()
        .toolChoice(ToolChoice.ofAuto(ToolChoiceAuto.builder().build()))
        .cacheOptions(WHOLE_CONVERSATION);
  }

  private AnthropicChatOptions.Builder pinned() {
    return AnthropicChatOptions.builder()
        .model(modelId())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()));
  }
}
