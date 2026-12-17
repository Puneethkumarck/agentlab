package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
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
}
