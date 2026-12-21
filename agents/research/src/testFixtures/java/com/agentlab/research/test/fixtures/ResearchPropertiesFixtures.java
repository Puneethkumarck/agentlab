package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.research.application.config.ResearchProperties;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

@NoArgsConstructor(access = PRIVATE)
public final class ResearchPropertiesFixtures {

  public static final AgentModelProperties MODEL =
      new AgentModelProperties(
          "scripted",
          Map.of("scripted", "scripted-model"),
          Map.of("scripted", "scripted-fallback-model"),
          1024,
          "medium",
          null,
          null,
          Map.of("scripted-model", ModelPrice.FREE, "scripted-fallback-model", ModelPrice.FREE),
          null);

  public static final ResearchProperties SCRIPTED = withRun(10, 60_000);

  public static ResearchProperties withRun(int maxSteps, long tokenBudget) {
    return properties(maxSteps, tokenBudget, ResearchProperties.Loop.FRAMEWORK);
  }

  public static ResearchProperties withLoop(ResearchProperties.Loop loop) {
    return properties(10, 60_000, loop);
  }

  private static ResearchProperties properties(
      int maxSteps, long tokenBudget, ResearchProperties.Loop loop) {
    return new ResearchProperties(
        new ResearchProperties.Prompt("v5", "v2"),
        new ResearchProperties.Tools(30),
        new ResearchProperties.Run(maxSteps, tokenBudget, Duration.ofMinutes(2)),
        loop);
  }

  public static AgentModelProperties modelOn(String provider, Map<String, String> pinnedIds) {
    return new AgentModelProperties(
        provider, pinnedIds, pinnedIds, 8192, "medium", null, null, null, null);
  }

  public static Binder loopBinder(String loop) {
    return new Binder(new MapConfigurationPropertySource(Map.of("research.loop", loop)));
  }
}
