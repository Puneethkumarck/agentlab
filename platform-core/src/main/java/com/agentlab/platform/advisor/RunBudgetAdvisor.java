package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.Step;
import com.agentlab.platform.run.ToolCallRequest;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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

/**
 * Enforces a run's budget and stop rules on every model call of the framework loop (AG-L1 to
 * AG-L3). Ordered inside the tool-calling advisor, it checks the step cap and budget before each
 * call, and the budget, goal and stagnation after each reply. On a stop it records the outcome on
 * the {@link RunContext} and returns a reply with no tool calls, so the loop ends without running
 * them and without an exception. Requests that carry no run context pass through.
 */
@Slf4j
public class RunBudgetAdvisor implements CallAdvisor {

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 10;

  private static final JsonMapper CANONICAL =
      JsonMapper.builder()
          .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
          .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
          .build();

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = runOf(request.prompt()).orElse(null);
    if (run == null) {
      return chain.nextCall(request);
    }
    var refused = run.beforeModelCall();
    if (refused.isPresent()) {
      return stopped(run, refused.get(), request);
    }
    var response = chain.nextCall(request);
    var reply = response.chatResponse();
    var stop = run.afterModelCall(tokensOf(reply), stepOf(reply));
    return stop.isPresent() ? stopped(run, stop.get(), request) : response;
  }

  @Override
  public String getName() {
    return "run-budget";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }

  static Optional<RunContext> runOf(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
            && options.getToolContext() != null
            && options.getToolContext().get(RunContext.KEY) instanceof RunContext run
        ? Optional.of(run)
        : Optional.empty();
  }

  private static long tokensOf(ChatResponse reply) {
    if (reply == null) {
      return 0;
    }
    var total = reply.getMetadata().getUsage().getTotalTokens();
    return total == null ? 0 : total;
  }

  private static Step stepOf(ChatResponse reply) {
    if (reply == null) {
      return Step.of();
    }
    var calls =
        reply.getResults().stream()
            .flatMap(generation -> generation.getOutput().getToolCalls().stream())
            .map(call -> new ToolCallRequest(call.name(), canonical(call.arguments())))
            .collect(Collectors.toSet());
    return new Step(calls);
  }

  static String canonical(String arguments) {
    try {
      return CANONICAL.writeValueAsString(CANONICAL.readValue(arguments, Object.class));
    } catch (JacksonException notJson) {
      return arguments;
    }
  }

  private static ChatClientResponse stopped(
      RunContext run, RunOutcome outcome, ChatClientRequest request) {
    log.info("run {} stopped: {} after {}", run.id(), outcome, run.usage());
    var empty = new ChatResponse(List.of(new Generation(new AssistantMessage(""))));
    return ChatClientResponse.builder().chatResponse(empty).context(request.context()).build();
  }
}
