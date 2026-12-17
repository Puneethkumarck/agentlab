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

@RequiredArgsConstructor
public class GuardAdvisor implements CallAdvisor {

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
