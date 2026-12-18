package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import java.util.function.Function;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

public class ReferencesToolCallbacks {

  public Function<Object[], ToolCallback[]> tools() {
    return ToolCallbacks::from;
  }
}
