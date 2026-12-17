package com.agentlab.platform.eval;

import java.util.Map;

import org.jspecify.annotations.Nullable;

public record ExpectedCall(String tool, Map<String, String> arguments) {

  public ExpectedCall(String tool, @Nullable Map<String, String> arguments) {
    this.tool = tool;
    this.arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
  }
}
