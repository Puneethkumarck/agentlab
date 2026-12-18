package com.agentlab.research.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.EvalDataset.JudgeSettings;
import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.judge.ChatModelGroundednessJudge;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.ModelPrices;

import com.anthropic.models.messages.OutputConfig;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;

@NoArgsConstructor(access = PRIVATE)
public final class JudgeFactory {

  private static final String ANTHROPIC = "anthropic";
  private static final String PROMPT_ID = "groundedness-judge";

  public static Optional<Judge> groundedness(
      @Nullable JudgeSettings settings, AgentModelProperties model, ChatModel chatModel) {
    if (settings == null || !ANTHROPIC.equals(model.providerKey())) {
      return Optional.empty();
    }
    var prices = new ModelPrices(Objects.requireNonNull(model.prices()));
    prices.of(Objects.requireNonNull(settings.model()));
    return Optional.of(
        new ChatModelGroundednessJudge(
            chatModel,
            options(settings, model),
            prices,
            new PromptRegistry().load(PROMPT_ID, Objects.requireNonNull(settings.prompt()))));
  }

  public static AnthropicChatOptions options(JudgeSettings settings, AgentModelProperties model) {
    return AnthropicChatOptions.builder()
        .model(settings.model())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()))
        .build();
  }
}
