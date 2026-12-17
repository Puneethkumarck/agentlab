package com.agentlab.platform.run;

import java.util.Set;

/**
 * One model call plus the tool calls its reply asks for. Calls asked for together belong to the
 * same step, and their order does not matter.
 */
public record Step(Set<ToolCallRequest> toolCalls) {

  public Step {
    toolCalls = Set.copyOf(toolCalls);
  }

  public static Step of(ToolCallRequest... toolCalls) {
    return new Step(Set.of(toolCalls));
  }

  public boolean calls(String toolName) {
    return toolCalls.stream().anyMatch(call -> call.name().equals(toolName));
  }
}
