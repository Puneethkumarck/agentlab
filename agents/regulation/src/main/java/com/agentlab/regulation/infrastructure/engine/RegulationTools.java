package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.tool.AgentTools;
import com.agentlab.regulation.application.config.AnswerProperties;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

@Component
public class RegulationTools implements ToolCallbackProvider {

  private final ToolCallback[] callbacks;

  public RegulationTools(
      ProvisionTools provisions,
      GraphTools graph,
      FinalAnswerTool finalAnswer,
      AnswerProperties properties) {
    this.callbacks =
        switch (properties.variant()) {
          case ONE_SEARCH -> AgentTools.from(finalAnswer.callback());
          case SEARCH -> AgentTools.from(provisions, finalAnswer.callback());
          case GRAPH, LANGGRAPH -> AgentTools.from(provisions, graph, finalAnswer.callback());
        };
  }

  @Override
  public ToolCallback[] getToolCallbacks() {
    return callbacks.clone();
  }
}
