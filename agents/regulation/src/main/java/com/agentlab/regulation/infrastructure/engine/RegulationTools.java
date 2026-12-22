package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.tool.AgentTools;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

@Component
public class RegulationTools implements ToolCallbackProvider {

  private final ToolCallback[] callbacks;

  public RegulationTools(ProvisionTools provisions, FinalAnswerTool finalAnswer) {
    this.callbacks = AgentTools.from(provisions, finalAnswer.callback());
  }

  @Override
  public ToolCallback[] getToolCallbacks() {
    return callbacks.clone();
  }
}
