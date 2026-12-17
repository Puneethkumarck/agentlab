package com.agentlab.research.application.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ResearchPropertiesTest {

  private static final ResearchProperties.Model MODEL =
      new ResearchProperties.Model(
          "anthropic", Map.of("anthropic", "claude-opus-5-5"), 8192, "medium");
  private static final ResearchProperties.Prompt PROMPT = new ResearchProperties.Prompt("v4", "v2");
  private static final ResearchProperties.Tools TOOLS = new ResearchProperties.Tools(8000);

  @Test
  void shouldUseDefaultBudgetWhenRunIsNotConfigured() {
    // when
    var properties = new ResearchProperties(MODEL, PROMPT, TOOLS, null, null, null);

    // then
    assertThat(properties.run().budget()).isEqualTo(RunBudget.defaults());
  }

  @Test
  void shouldRunFrameworkLoopWhenLoopIsNotConfigured() {
    // when
    var properties = new ResearchProperties(MODEL, PROMPT, TOOLS, null, null, null);

    // then
    assertThat(properties.loop()).isEqualTo(ResearchProperties.Loop.FRAMEWORK);
  }

  @Test
  void shouldUseDefaultTimeoutWhenOnlyTimeoutIsMissing() {
    // when
    var run = new ResearchProperties.Run(3, 1_000, null);

    // then
    assertThat(run.budget()).isEqualTo(new RunBudget(3, 1_000, RunBudget.DEFAULT_TIMEOUT));
  }

  @Test
  void shouldGiveGuardsOneSecondWhenGuardIsNotConfigured() {
    // when
    var properties = new ResearchProperties(MODEL, PROMPT, TOOLS, null, null, null);

    // then
    assertThat(properties.guard()).isEqualTo(new ResearchProperties.Guard(Duration.ofSeconds(1)));
  }

  @Test
  void shouldGiveGuardsOneSecondWhenOnlyTimeoutIsMissing() {
    // when
    var guard = new ResearchProperties.Guard(null);

    // then
    assertThat(guard.timeout()).isEqualTo(Duration.ofSeconds(1));
  }
}
