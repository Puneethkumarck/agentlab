package com.agentlab.platform.eval;

import java.util.Map;

public record ToolCall(String tool, Map<String, String> arguments) {

  public ToolCall {
    arguments = Map.copyOf(arguments);
  }
}
