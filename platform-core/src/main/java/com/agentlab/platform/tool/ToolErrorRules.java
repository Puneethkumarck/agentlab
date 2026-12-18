package com.agentlab.platform.tool;

import java.util.List;

public record ToolErrorRules(List<ToolErrorRule> rules) {

  public ToolErrorRules {
    rules = List.copyOf(rules);
  }
}
