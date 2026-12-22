package com.agentlab.fixtures.architecture.langgraphindomain.domain;

import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.state.AgentState;

public class GraphInDomain {

  private final CompiledGraph<AgentState> graph;

  public GraphInDomain(CompiledGraph<AgentState> graph) {
    this.graph = graph;
  }

  public CompiledGraph<AgentState> graph() {
    return graph;
  }
}
