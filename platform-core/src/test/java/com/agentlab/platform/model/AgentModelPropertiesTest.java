package com.agentlab.platform.model;

import static com.agentlab.platform.model.ScreeningFixtures.HAIKU;
import static com.agentlab.platform.model.ScreeningFixtures.HAIKU_ID;
import static com.agentlab.platform.model.ScreeningFixtures.OPUS;
import static com.agentlab.platform.model.ScreeningFixtures.SONNET;
import static com.agentlab.platform.model.ScreeningFixtures.screening;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AgentModelPropertiesTest {

  private static final AgentModelProperties MODEL =
      new AgentModelProperties(
          "anthropic",
          Map.of("anthropic", "claude-opus-5-5"),
          Map.of("anthropic", "claude-sonnet-5-5"),
          null,
          null,
          null,
          null,
          Map.of("claude-opus-5-5", OPUS, "claude-sonnet-5-5", SONNET),
          null);

  @Test
  void shouldGivePinnedIdOfSelectedProviderIgnoringCase() {
    // given
    var model =
        new AgentModelProperties(
            " Anthropic ", MODEL.ids(), MODEL.fallbackIds(), null, null, null, null, null, null);

    // when
    var pinnedId = model.pinnedId();

    // then
    assertThat(pinnedId).isEqualTo("claude-opus-5-5");
  }

  @Test
  void shouldGiveFallbackIdOfSelectedProvider() {
    // when
    var fallbackId = MODEL.fallbackId();

    // then
    assertThat(fallbackId).isEqualTo("claude-sonnet-5-5");
  }

  @Test
  void shouldGivePricesOfPinnedAndFallbackModels() {
    // when
    var prices = MODEL.selectedPrices();

    // then
    assertThat(prices).isEqualTo(Map.of("claude-opus-5-5", OPUS, "claude-sonnet-5-5", SONNET));
  }

  @Test
  void shouldFailWhenSelectedModelHasNoPrice() {
    // given
    var model =
        new AgentModelProperties(
            "anthropic",
            MODEL.ids(),
            MODEL.fallbackIds(),
            null,
            null,
            null,
            null,
            Map.of("claude-opus-5-5", OPUS),
            null);

    // when/then
    assertThatThrownBy(model::selectedPrices)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No price for model claude-sonnet-5-5; set agentlab.model.prices");
  }

  @Test
  void shouldFailWhenSelectedProviderHasNoPinnedId() {
    // given
    var model =
        new AgentModelProperties(
            "openai", MODEL.ids(), Map.of(), null, null, null, null, null, null);

    // when/then
    assertThatThrownBy(model::pinnedId)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No pinned model ID for provider openai; set agentlab.model.ids.openai");
  }

  @Test
  void shouldFailWhenSelectedProviderHasNoFallbackId() {
    // given
    var model =
        new AgentModelProperties(
            "Ollama", Map.of("ollama", "qwen3:8b"), Map.of(), null, null, null, null, null, null);

    // when/then
    assertThatThrownBy(model::fallbackId)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "No fallback model ID for provider Ollama; set agentlab.model.fallback-ids.ollama");
  }

  @Test
  void shouldAskForEightThousandTokensWhenNotConfigured() {
    // when
    var maxTokens = MODEL.maxTokens();

    // then
    assertThat(maxTokens).isEqualTo(8192);
  }

  @Test
  void shouldAskForMediumEffortWhenNotConfigured() {
    // when
    var effort = MODEL.effort();

    // then
    assertThat(effort).isEqualTo("medium");
  }

  @Test
  void shouldRetryThreeTimesWithBackoffWhenRetryIsNotConfigured() {
    // when
    var retry = MODEL.retry();

    // then
    assertThat(retry)
        .isEqualTo(
            new AgentModelProperties.Retry(3, Duration.ofMillis(500), 2.0, Duration.ofSeconds(5)));
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 4})
  void shouldRejectRetriesOutsideZeroToThree(int maxRetries) {
    // when/then
    assertThatThrownBy(() ->
            new AgentModelProperties.Retry(
                maxRetries, Duration.ofMillis(1), 2.0, Duration.ofSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("agentlab.model.retry.max-retries must be 0 to 3: " + maxRetries);
  }

  @Test
  void shouldUseDefaultCircuitBreakerWhenNotConfigured() {
    // when
    var breaker = MODEL.circuitBreaker();

    // then
    assertThat(breaker)
        .isEqualTo(new AgentModelProperties.CircuitBreaker(50, 10, 5, Duration.ofSeconds(30)));
  }

  @Test
  void shouldGiveTheScreeningModelWithItsOwnLimitAndEffort() {
    // given
    var model = screening(Map.of("anthropic", HAIKU_ID), 1024, "medium");

    // when
    var screening = model.screeningModel();

    // then
    assertThat(screening).contains(new ScreeningModel(HAIKU_ID, 1024, "medium"));
  }

  @Test
  void shouldScreenAtLowEffortUnlessSet() {
    // given
    var model = screening(Map.of("anthropic", HAIKU_ID), 1024, null);

    // when
    var screening = model.screeningModel();

    // then
    assertThat(screening).contains(new ScreeningModel(HAIKU_ID, 1024, "low"));
  }

  @Test
  void shouldHaveNoScreeningModelUnlessSet() {
    // when
    var screening = MODEL.screeningModel();

    // then
    assertThat(screening).isEmpty();
  }

  @Test
  void shouldSelectThePriceOfTheScreeningModelToo() {
    // given
    var model = screening(Map.of("anthropic", HAIKU_ID), 1024, null);

    // when
    var prices = model.selectedPrices();

    // then
    assertThat(prices)
        .isEqualTo(Map.of("claude-opus-5-5", OPUS, "claude-sonnet-5-5", SONNET, HAIKU_ID, HAIKU));
  }

  @Test
  void shouldFailWhenTheScreeningModelHasNoPrice() {
    // given
    var model = screening(Map.of("anthropic", "unpriced"), 1024, null);

    // when/then
    assertThatThrownBy(model::selectedPrices)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No price for model unpriced; set agentlab.model.prices");
  }

  @Test
  void shouldFailWhenTheSelectedProviderHasNoScreeningId() {
    // given
    var model = screening(Map.of("ollama", "qwen3:8b"), 1024, null);

    // when/then
    assertThatThrownBy(model::selectedPrices)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "No screening model ID for provider anthropic;"
                + " set agentlab.model.screening.ids.anthropic");
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(ints = {0, -1})
  void shouldRefuseAScreeningModelWithoutAnOutputLimit(Integer maxTokens) {
    // when/then
    assertThatThrownBy(() -> screening(Map.of("anthropic", HAIKU_ID), maxTokens, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("agentlab.model.screening.max-tokens must be set and above 0: " + maxTokens);
  }
}
