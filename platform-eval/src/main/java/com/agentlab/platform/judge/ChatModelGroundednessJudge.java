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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

public final class ChatModelGroundednessJudge implements Judge {

  private static final String ANSWER = "answer";
  private static final String LOOKED_UP = "looked_up";
  private static final String TOOL_RESULT = "tool_result";
  private static final String ERROR_PLACEHOLDER = "{error}";

  private final ChatModel model;
  private final ChatOptions options;
  private final ModelPrices prices;
  private final VersionedPrompt prompt;
  private final VersionedPrompt repair;

  public ChatModelGroundednessJudge(
      ChatModel model,
      ChatOptions options,
      ModelPrices prices,
      VersionedPrompt prompt,
      VersionedPrompt repair) {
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
    this.repair = repair;
  }

  @Override
  public String model() {
    return options.getModel();
  }

  @Override
  public String promptVersion() {
    return prompt.version();
  }

  @Override
  public JudgeVerdict judge(JudgeInput input) {
    var messages = new ArrayList<Message>();
    messages.add(new SystemMessage(prompt.text()));
    messages.add(new UserMessage(userMessage(input)));
    var cost = BigDecimal.ZERO;
    try {
      var first = call(messages);
      cost = first.cost();
      var verdict = JudgeVerdicts.parse(first.text(), prompt.version(), cost);
      if (verdict.result() != JudgeVerdict.Result.ERROR) {
        return verdict;
      }
      messages.add(new AssistantMessage(first.text()));
      messages.add(new UserMessage(repair.text().replace(ERROR_PLACEHOLDER, verdict.reason())));
      var second = call(messages);
      cost = cost.add(second.cost());
      return JudgeVerdicts.parse(second.text(), prompt.version(), cost);
    } catch (RuntimeException e) {
      return new JudgeVerdict(
          JudgeVerdict.Result.ERROR,
          "judge failed: %s: %s".formatted(e.getClass().getSimpleName(), e.getMessage()),
          prompt.version(),
          cost);
    }
  }

  private Reply call(List<Message> messages) {
    var request = new Prompt(List.copyOf(messages), options.mutate().build());
    ChatResponse reply = model.call(request);
    var text = ModelReplies.output(reply).map(AssistantMessage::getText).orElse(null);
    var cost =
        ModelReplies.model(request, reply)
            .map(id -> prices.of(id).cost(ModelReplies.usage(reply)))
            .orElse(BigDecimal.ZERO);
    return new Reply(text == null ? "" : text, cost);
  }

  private static String userMessage(JudgeInput input) {
    return Stream.concat(
            Stream.of(Fence.wrap(ANSWER, ANSWER, input.answer())),
            input.sources().stream().map(ChatModelGroundednessJudge::fenced))
        .collect(Collectors.joining("\n\n"));
  }

  private static String fenced(SourceEvidence source) {
    var name = String.valueOf(source.index());
    return Fence.wrap(LOOKED_UP, name, source.source())
        + "\n"
        + Fence.wrap(TOOL_RESULT, name, source.toolResult());
  }

  private record Reply(String text, BigDecimal cost) {}
}
