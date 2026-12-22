package com.agentlab.platform.advisor;

import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;

@RequiredArgsConstructor
public class GuardAdvisor implements CallAdvisor {

  public static final String INPUT = "agentlab-guard-input";

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 5;

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final Guardrails guardrails;
  private final Set<String> fieldsTheAgentChecks;

  public GuardAdvisor(Guardrails guardrails) {
    this(guardrails, Set.of());
  }

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = RunBudgetAdvisor.runOf(request.prompt()).orElse(null);
    if (run == null || run.stopOutcome().isPresent()) {
      return chain.nextCall(request);
    }
    if (run.ownSteps() == 0
        && request.context().get(INPUT) instanceof String input
        && !guardrails.checkInput(run, input)) {
      return RunBudgetAdvisor.emptyReply(request);
    }
    var response = chain.nextCall(request);
    var reply = response.chatResponse();
    if (reply == null || (run.stopOutcome().isPresent() && !isLate(reply, run))) {
      return response;
    }
    return guardrails.checkOutput(run, written(reply, run, fieldsTheAgentChecks))
        ? response
        : RunBudgetAdvisor.emptyReply(request);
  }

  public static String written(ChatResponse reply, RunContext run) {
    return written(reply, run, Set.of());
  }

  private static String written(ChatResponse reply, RunContext run, Set<String> leftOut) {
    List<String> parts = new ArrayList<>();
    for (var generation : reply.getResults()) {
      var output = generation.getOutput();
      var text = output.getText();
      if (text != null && !text.isBlank()) {
        parts.add(text);
        parts.addAll(stringsOfJson(text));
      }
      output.getToolCalls().stream()
          .filter(call -> run.goalTool().filter(call.name()::equals).isPresent())
          .forEach(call -> parts.addAll(decodedStrings(call.arguments(), leftOut)));
    }
    return String.join("\n", parts);
  }

  private static List<String> stringsOfJson(String text) {
    var start = text.stripLeading();
    return start.startsWith("{") || start.startsWith("[")
        ? decodedStrings(text, Set.of())
        : List.of();
  }

  private static List<String> decodedStrings(String arguments, Set<String> leftOut) {
    try {
      List<String> values = new ArrayList<>();
      var json = JSON.readTree(arguments);
      if (json instanceof ObjectNode fields) {
        fields.remove(leftOut);
      }
      collect(json, values);
      return List.copyOf(values);
    } catch (JacksonException exception) {
      return List.of(arguments);
    }
  }

  private static void collect(JsonNode node, List<String> values) {
    if (node.isString()) {
      values.add(node.asString());
    } else if (node.isContainer()) {
      for (var child : node) {
        collect(child, values);
      }
    }
  }

  private static boolean isLate(ChatResponse reply, RunContext run) {
    return run.keepsLateReply()
        && ModelReplies.output(reply)
            .map(AssistantMessage::getText)
            .filter(text -> !text.isBlank())
            .isPresent();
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
