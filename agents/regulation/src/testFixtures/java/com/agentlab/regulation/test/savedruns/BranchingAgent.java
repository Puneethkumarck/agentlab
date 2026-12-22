package com.agentlab.regulation.test.savedruns;

import java.util.List;
import java.util.function.Function;

import org.springframework.context.ConfigurableApplicationContext;

public record BranchingAgent(
    boolean hasKey, Function<List<String>, ConfigurableApplicationContext> start) {

  private static final List<String> SETTINGS =
      List.of(
          "--regulation.variant=langgraph",
          "--server.port=0",
          "--server.address=127.0.0.1",
          "--application.schedule.deleteOldRuns.initial-delay=PT24H",
          "--management.otlp.metrics.export.enabled=false",
          "--logging.level.root=ERROR");

  static BranchingAgent none() {
    return new BranchingAgent(
        false,
        settings -> {
          throw new IllegalStateException("There is no agent to branch with");
        });
  }

  ConfigurableApplicationContext started() {
    return start.apply(SETTINGS);
  }
}
