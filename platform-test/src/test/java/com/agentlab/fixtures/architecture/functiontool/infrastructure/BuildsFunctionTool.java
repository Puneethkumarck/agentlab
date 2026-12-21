package com.agentlab.fixtures.architecture.functiontool.infrastructure;

import java.util.function.Function;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;

public class BuildsFunctionTool {

  public ToolCallback tool(Function<String, String> lookUp) {
    return FunctionToolCallback.builder("look_up", lookUp).inputType(String.class).build();
  }
}
