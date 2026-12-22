package com.agentlab.fixtures.architecture.compliant.infrastructure.engine;

import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.state.AgentState;

public class GraphLoop {

  private final CompiledGraph<AgentState> graph;

  public GraphLoop(CompiledGraph<AgentState> graph) {
    this.graph = graph;
  }

  public CompiledGraph<AgentState> graph() {
    return graph;
  }
}
