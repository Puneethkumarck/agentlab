package com.agentlab.research.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ResearchPropertiesTest {

  private static final ResearchProperties.Model MODEL =
      new ResearchProperties.Model(
          "anthropic",
          Map.of("anthropic", "claude-opus-5-5"),
          Map.of("anthropic", "claude-sonnet-5-5"),
          8192,
          "medium",
          null,
          null);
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

  @ParameterizedTest
  @ValueSource(strings = {"PT0S", "PT-1S"})
  void shouldRejectNonPositiveGuardTimeout(String timeout) {
    // when/then
    assertThatThrownBy(() -> new ResearchProperties.Guard(Duration.parse(timeout)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("research.guard.timeout must be positive: " + Duration.parse(timeout));
  }

  @Test
  void shouldGiveFallbackIdOfSelectedProvider() {
    // when
    var fallbackId = MODEL.fallbackId();

    // then
    assertThat(fallbackId).isEqualTo("claude-sonnet-5-5");
  }

  @Test
  void shouldFailWhenSelectedProviderHasNoFallbackId() {
    // given
    var model =
        new ResearchProperties.Model(
            "Ollama", Map.of("ollama", "qwen3:8b"), Map.of(), 8192, "medium", null, null);

    // when/then
    assertThatThrownBy(model::fallbackId)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "No fallback model ID for provider Ollama; set research.model.fallback-ids.ollama");
  }

  @Test
  void shouldRetryThreeTimesWithBackoffWhenRetryIsNotConfigured() {
    // when
    var retry = MODEL.retry();

    // then
    assertThat(retry)
        .isEqualTo(
            new ResearchProperties.Retry(3, Duration.ofMillis(500), 2.0, Duration.ofSeconds(5)));
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 4})
  void shouldRejectRetriesOutsideZeroToThree(int maxRetries) {
    // when/then
    assertThatThrownBy(() ->
            new ResearchProperties.Retry(
                maxRetries, Duration.ofMillis(1), 2.0, Duration.ofSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("research.model.retry.max-retries must be 0 to 3: " + maxRetries);
  }

  @Test
  void shouldUseDefaultCircuitBreakerWhenNotConfigured() {
    // when
    var breaker = MODEL.circuitBreaker();

    // then
    assertThat(breaker)
        .isEqualTo(new ResearchProperties.CircuitBreaker(50, 10, 5, Duration.ofSeconds(30)));
  }
}
