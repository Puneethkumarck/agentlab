package com.agentlab.fixtures.architecture.langgraphinapplication.application.config;

import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.state.AgentState;

public class GraphInApplication {

  private final CompiledGraph<AgentState> graph;

  public GraphInApplication(CompiledGraph<AgentState> graph) {
    this.graph = graph;
  }

  public CompiledGraph<AgentState> graph() {
    return graph;
  }
}
