package com.agentlab.coach.infrastructure.engine;

import com.agentlab.platform.tool.AgentTools;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

@Component
public class CoachTools implements ToolCallbackProvider {

  private final ToolCallback[] callbacks;

  public CoachTools(
      ConceptTool concepts, ProgressTool progress, RecallTool recall, FinalAnswerTool finalAnswer) {
    this.callbacks = AgentTools.from(concepts, progress, recall, finalAnswer.callback());
  }

  @Override
  public ToolCallback[] getToolCallbacks() {
    return callbacks.clone();
  }
}
