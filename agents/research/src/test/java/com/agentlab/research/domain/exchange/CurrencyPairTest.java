package com.agentlab.research.domain.exchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.research.domain.exceptions.UnknownCurrencyException;

import java.util.Currency;

import org.junit.jupiter.api.Test;

class CurrencyPairTest {

  @Test
  void shouldParseIsoCodesIgnoringCase() {
    // when
    var pair = CurrencyPair.of("nok", "EUR");

    // then
    assertThat(pair)
        .isEqualTo(new CurrencyPair(Currency.getInstance("NOK"), Currency.getInstance("EUR")));
  }

  @Test
  void shouldFailOnUnknownCurrencyCode() {
    // when/then
    assertThatThrownBy(() -> CurrencyPair.of("BTC", "EUR"))
        .isInstanceOf(UnknownCurrencyException.class)
        .hasMessage("BTC is not an ISO 4217 currency code");
  }

  @Test
  void shouldPrintAsBaseSlashQuote() {
    // when
    var text = CurrencyPair.of("NOK", "EUR").toString();

    // then
    assertThat(text).isEqualTo("NOK/EUR");
  }
}
