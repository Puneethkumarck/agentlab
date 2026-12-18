package com.agentlab.platform.judge;

import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.JudgeVerdicts;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.VersionedPrompt;
import com.agentlab.platform.run.ModelPrices;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

public final class ChatModelGroundednessJudge implements Judge {

  private static final String ANSWER = "answer";
  private static final String SOURCE = "source";

  private final ChatModel model;
  private final ChatOptions options;
  private final ModelPrices prices;
  private final VersionedPrompt prompt;

  public ChatModelGroundednessJudge(
      ChatModel model, ChatOptions options, ModelPrices prices, VersionedPrompt prompt) {
    if (options instanceof ToolCallingChatOptions tools
        && tools.getToolCallbacks() != null
        && !tools.getToolCallbacks().isEmpty()) {
      throw new IllegalArgumentException(
          "The groundedness judge is offered no tools, but its options name some");
    }
    this.model = model;
    this.options = options;
    this.prices = prices;
    this.prompt = prompt;
  }

  @Override
  public String promptVersion() {
    return prompt.version();
  }

  @Override
  public JudgeVerdict judge(JudgeInput input) {
    var request =
        new Prompt(
            List.of(new SystemMessage(prompt.text()), new UserMessage(userMessage(input))),
            options.mutate().build());
    ChatResponse reply;
    try {
      reply = model.call(request);
    } catch (RuntimeException e) {
      return new JudgeVerdict(
          JudgeVerdict.Result.ERROR,
          "judge failed: %s: %s".formatted(e.getClass().getSimpleName(), e.getMessage()),
          prompt.version(),
          BigDecimal.ZERO);
    }
    var text = ModelReplies.output(reply).map(AssistantMessage::getText).orElse("");
    return JudgeVerdicts.parse(text == null ? "" : text, prompt.version(), cost(request, reply));
  }

  private BigDecimal cost(Prompt request, ChatResponse reply) {
    return ModelReplies.model(request, reply)
        .map(id -> prices.of(id).cost(ModelReplies.usage(reply)))
        .orElse(BigDecimal.ZERO);
  }

  private static String userMessage(JudgeInput input) {
    return Stream.concat(
            Stream.of(Fence.wrap(ANSWER, ANSWER, input.answer())),
            input.sources().stream().map(ChatModelGroundednessJudge::fenced))
        .collect(Collectors.joining("\n\n"));
  }

  private static String fenced(SourceEvidence source) {
    return Fence.wrap(
        SOURCE,
        String.valueOf(source.index()),
        "looked up: " + source.source() + "\ntool result: " + source.toolResult());
  }
}
