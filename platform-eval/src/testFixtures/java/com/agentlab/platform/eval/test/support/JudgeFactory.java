package com.agentlab.platform.eval.test.support;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.EvalDataset.JudgeSettings;
import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.eval.JudgeVerdicts;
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
  private static final String REPAIR_ID = "groundedness-judge-repair";
  private static final String REPAIR_VERSION = "v1";

  public static Optional<Judge> groundedness(
      String promptId,
      @Nullable JudgeSettings settings,
      AgentModelProperties model,
      ChatModel chatModel) {
    if (settings == null || !ANTHROPIC.equals(model.providerKey())) {
      return Optional.empty();
    }
    var judgeModel = Objects.requireNonNull(settings.model());
    if (judgeModel.equals(model.pinnedId())) {
      throw new IllegalArgumentException(
          "The groundedness judge must run on another model than the agent's %s (AG-E6)"
              .formatted(judgeModel));
    }
    var prices = new ModelPrices(Objects.requireNonNull(model.prices()));
    prices.of(judgeModel);
    var version = Objects.requireNonNull(settings.prompt());
    var registry = new PromptRegistry();
    return Optional.of(
        new ChatModelGroundednessJudge(
            chatModel,
            options(settings, model),
            prices,
            registry.load(promptId, version),
            registry.load(REPAIR_ID, REPAIR_VERSION)));
  }

  public static AnthropicChatOptions options(JudgeSettings settings, AgentModelProperties model) {
    return AnthropicChatOptions.builder()
        .model(settings.model())
        .maxTokens(model.maxTokens())
        .effort(OutputConfig.Effort.of(model.effort()))
        .outputSchema(JudgeVerdicts.SCHEMA)
        .build();
  }
}
