package com.agentlab.platform.run;

import java.util.Set;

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
