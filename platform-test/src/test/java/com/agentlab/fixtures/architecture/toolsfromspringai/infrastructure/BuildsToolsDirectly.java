package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

public class BuildsToolsDirectly {

  public ToolCallback[] tools(Object toolObject) {
    return ToolCallbacks.from(toolObject);
  }
}
