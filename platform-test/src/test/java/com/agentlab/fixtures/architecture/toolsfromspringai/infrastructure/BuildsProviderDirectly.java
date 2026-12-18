package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;

public class BuildsProviderDirectly {

  public ToolCallbackProvider tools(Object toolObject) {
    return MethodToolCallbackProvider.builder().toolObjects(toolObject).build();
  }
}
