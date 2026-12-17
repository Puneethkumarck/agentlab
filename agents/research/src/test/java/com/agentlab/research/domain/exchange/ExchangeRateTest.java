package com.agentlab.research.domain.exchange;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.RATE_DATE;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ExchangeRateTest {

  @Test
  void shouldConvertAmountToQuoteCurrencyMinorUnit() {
    // given
    var rate = new ExchangeRate(NOK_EUR, new BigDecimal("0.0851"), RATE_DATE, FETCHED_AT);

    // when
    var converted = rate.convert(new BigDecimal("100"));

    // then
    assertThat(converted).isEqualTo(new BigDecimal("8.51"));
  }

  @Test
  void shouldRoundHalfEven() {
    // given
    var rate = new ExchangeRate(NOK_EUR, new BigDecimal("0.08525"), RATE_DATE, FETCHED_AT);

    // when
    var converted = rate.convert(new BigDecimal("100"));

    // then
    assertThat(converted).isEqualTo(new BigDecimal("8.52"));
  }

  @Test
  void shouldUseZeroDecimalsForYen() {
    // given
    var rate =
        new ExchangeRate(
            CurrencyPair.of("EUR", "JPY"), new BigDecimal("161.237"), RATE_DATE, FETCHED_AT);

    // when
    var converted = rate.convert(new BigDecimal("10"));

    // then
    assertThat(converted).isEqualTo(new BigDecimal("1612"));
  }
}
