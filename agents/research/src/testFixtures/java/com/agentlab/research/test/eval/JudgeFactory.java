package com.agentlab.research.test.eval;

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
  private static final String PROMPT_ID = "groundedness-judge";
  private static final String REPAIR_ID = "groundedness-judge-repair";

  public static Optional<Judge> groundedness(
      @Nullable JudgeSettings settings, AgentModelProperties model, ChatModel chatModel) {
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
            registry.load(PROMPT_ID, version),
            registry.load(REPAIR_ID, version)));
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
