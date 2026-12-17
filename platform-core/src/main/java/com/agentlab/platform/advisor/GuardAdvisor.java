package com.agentlab.platform.advisor;

import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;

/**
 * Runs the input guards on a run's raw input before its first model call, and the output guards on
 * every reply before any tool in it runs (AG-G3). A trip returns a reply with no tool calls, so the
 * loop ends; the run context holds {@code GUARD_TRIPPED}. Ordered inside any reminder advisor and
 * outside the budget advisor, so the budget still counts a refused reply.
 */
@RequiredArgsConstructor
public class GuardAdvisor implements CallAdvisor {

  /** Advisor parameter carrying the run's raw, untrusted input, such as the user's question. */
  public static final String INPUT = "agentlab-guard-input";

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 5;

  private final Guardrails guardrails;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = RunBudgetAdvisor.runOf(request.prompt()).orElse(null);
    if (run == null || run.stopOutcome().isPresent()) {
      return chain.nextCall(request);
    }
    if (run.usage().steps() == 0
        && request.context().get(INPUT) instanceof String input
        && !guardrails.checkInput(run, input)) {
      return RunBudgetAdvisor.emptyReply(request);
    }
    var response = chain.nextCall(request);
    var reply = response.chatResponse();
    if (reply == null || run.stopOutcome().isPresent()) {
      return response;
    }
    return guardrails.checkOutput(run, written(reply, run))
        ? response
        : RunBudgetAdvisor.emptyReply(request);
  }

  /** The reply's text and the arguments of its goal-tool calls: what could reach the user. */
  static String written(ChatResponse reply, RunContext run) {
    List<String> parts = new ArrayList<>();
    for (var generation : reply.getResults()) {
      var output = generation.getOutput();
      parts.add(Objects.requireNonNullElse(output.getText(), ""));
      output.getToolCalls().stream()
          .filter(call -> run.goalTool().equals(call.name()))
          .map(call -> call.arguments())
          .forEach(parts::add);
    }
    return String.join("\n", parts);
  }

  @Override
  public String getName() {
    return "guard";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }
}
