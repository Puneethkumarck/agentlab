package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ModelPriceTest {

  private static final ModelPrice OPUS =
      new ModelPrice(
          new BigDecimal("4"), new BigDecimal("20"), new BigDecimal("0.20"), new BigDecimal("5"));

  @Test
  void shouldPriceEachKindOfTokenPerMillion() {
    // given
    var usage = new TokenUsage(10_000, 2_000, 40_000, 0);

    // when
    var cost = OPUS.cost(usage);

    // then
    assertThat(cost).isEqualByComparingTo("0.088");
  }

  @Test
  void shouldPriceCacheWrites() {
    // given
    var usage = new TokenUsage(0, 0, 0, 1_000_000);

    // when
    var cost = OPUS.cost(usage);

    // then
    assertThat(cost).isEqualByComparingTo("5");
  }

  @Test
  void shouldCostNothingOnFreeModel() {
    // given
    var usage = new TokenUsage(10_000, 2_000, 0, 0);

    // when
    var cost = ModelPrice.FREE.cost(usage);

    // then
    assertThat(cost).isEqualByComparingTo("0");
  }

  @Test
  void shouldAddUsage() {
    // when
    var total = new TokenUsage(1, 2, 3, 4).plus(new TokenUsage(10, 20, 30, 40));

    // then
    assertThat(total).isEqualTo(new TokenUsage(11, 22, 33, 44));
  }

  @Test
  void shouldRejectNegativeTokens() {
    // when/then
    assertThatThrownBy(() -> new TokenUsage(-1, 0, 0, 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "token counts must not be negative: TokenUsage[input=-1, output=0, cacheRead=0, cacheWrite=0]");
  }

  @Test
  void shouldRejectNegativePrice() {
    // when/then
    assertThatThrownBy(() ->
            new ModelPrice(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("-1")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("prices must not be negative: 1, 1, 1, -1");
  }
}
