package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@Slf4j
public class RunBudgetAdvisor implements CallAdvisor {

  public static final String VOTE_KEY = "agentlab-vote";

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 10;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = runOf(request.prompt()).orElse(null);
    if (run == null) {
      return chain.nextCall(request);
    }
    var refused = run.reserveStep();
    if (refused.isPresent()) {
      return stopped(run, refused.get(), request);
    }
    var response = chain.nextCall(request);
    var reply = response.chatResponse();
    var stop =
        ModelReplies.refused(reply) && !isVote(request.prompt())
            ? run.afterRefusal(ModelReplies.tokens(reply))
            : run.afterModelCall(ModelReplies.tokens(reply), ModelReplies.step(reply));
    if (stop.isEmpty() || run.keepsLateReply()) {
      return response;
    }
    return stopped(run, stop.get(), request);
  }

  @Override
  public String getName() {
    return "run-budget";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }

  public static Optional<RunContext> runOf(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
            && options.getToolContext() != null
            && options.getToolContext().get(RunContext.KEY) instanceof RunContext run
        ? Optional.of(run)
        : Optional.empty();
  }

  private static boolean isVote(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
        && options.getToolContext() != null
        && options.getToolContext().containsKey(VOTE_KEY);
  }

  private static ChatClientResponse stopped(
      RunContext run, RunOutcome outcome, ChatClientRequest request) {
    log.info("run {} stopped: {} after {}", run.id(), outcome, run.usage());
    return emptyReply(request);
  }

  static ChatClientResponse emptyReply(ChatClientRequest request) {
    var empty = new ChatResponse(List.of(new Generation(new AssistantMessage(""))));
    return ChatClientResponse.builder().chatResponse(empty).context(request.context()).build();
  }
}
