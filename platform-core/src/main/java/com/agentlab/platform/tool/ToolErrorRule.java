package com.agentlab.platform.tool;

import java.util.List;

public record ToolErrorRule(
    List<Class<? extends RuntimeException>> types, String code, String fix) {

  public ToolErrorRule {
    types = List.copyOf(types);
  }

  boolean matches(Throwable cause) {
    return types.stream().anyMatch(type -> type.isInstance(cause));
  }
}
