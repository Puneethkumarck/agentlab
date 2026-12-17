package com.agentlab.research.infrastructure.engine;

public record ToolError(Body error) {

  public record Body(String code, String message, String fix) {}

  public static ToolError of(String code, String message, String fix) {
    return new ToolError(new Body(code, message, fix));
  }
}
