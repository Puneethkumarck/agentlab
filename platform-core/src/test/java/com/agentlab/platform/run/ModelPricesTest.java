package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ModelPricesTest {

  private static final ModelPrice OPUS =
      new ModelPrice(
          new BigDecimal("4"), new BigDecimal("20"), new BigDecimal("0.20"), new BigDecimal("5"));

  @Test
  void shouldGivePriceOfKnownModel() {
    // given
    var prices = new ModelPrices(Map.of("claude-opus-5-5", OPUS));

    // when
    var price = prices.of("claude-opus-5-5");

    // then
    assertThat(price).isEqualTo(OPUS);
  }

  @Test
  void shouldFailOnUnknownModel() {
    // given
    var prices = new ModelPrices(Map.of("claude-opus-5-5", OPUS));

    // when/then
    assertThatThrownBy(() -> prices.of("gpt-x"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No price for model gpt-x");
  }

  @Test
  void shouldPriceEachCallOfRunAtItsOwnModel() {
    // given
    var sonnet =
        new ModelPrice(
            new BigDecimal("2"),
            new BigDecimal("10"),
            new BigDecimal("0.10"),
            new BigDecimal("2.50"));
    var prices = new ModelPrices(Map.of("claude-opus-5-5", OPUS, "claude-sonnet-5-5", sonnet));
    var opusCall = new TokenUsage(3_000, 100, 0, 2_300);
    var sonnetCall = new TokenUsage(500, 100, 2_300, 0);

    // when
    var cost =
        prices.cost(
            List.of(
                new ModelCall("claude-opus-5-5", opusCall),
                new ModelCall("claude-sonnet-5-5", sonnetCall)));

    // then
    assertThat(cost).isEqualByComparingTo(OPUS.cost(opusCall).add(sonnet.cost(sonnetCall)));
  }

  @Test
  void shouldPriceCallOfUnpricedModelAtZero() {
    // given
    var prices = new ModelPrices(Map.of("claude-opus-5-5", OPUS));

    // when
    var cost = prices.cost(List.of(new ModelCall("gpt-x", new TokenUsage(1_000, 100, 0, 0))));

    // then
    assertThat(cost).isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  void shouldTellWhatReadsSavedAndWritesCostExtra() {
    // given
    var prices = new ModelPrices(Map.of("claude-opus-5-5", OPUS));
    var written = new TokenUsage(3_000, 100, 0, 2_300);
    var read = new TokenUsage(500, 100, 2_300, 0);
    var calls =
        List.of(
            new ModelCall("claude-opus-5-5", written),
            new ModelCall("claude-opus-5-5", read),
            new ModelCall("gpt-x", new TokenUsage(1_000, 100, 10, 10)));

    // when
    var effect = prices.cacheEffect(calls);

    // then
    var expected =
        new CacheEffect(
            OPUS.cost(new TokenUsage(2_800, 100, 0, 0)).subtract(OPUS.cost(read)),
            OPUS.cost(written).subtract(OPUS.cost(new TokenUsage(5_300, 100, 0, 0))));
    assertThat(effect)
        .usingRecursiveComparison()
        .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
        .isEqualTo(expected);
  }
}
