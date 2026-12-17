package com.agentlab.research.domain.exchange;

import com.agentlab.research.domain.exceptions.UnknownCurrencyException;

import java.util.Currency;
import java.util.Locale;

public record CurrencyPair(Currency base, Currency quote) {

  public static CurrencyPair of(String base, String quote) {
    return new CurrencyPair(currency(base), currency(quote));
  }

  private static Currency currency(String code) {
    var normalised = code.trim().toUpperCase(Locale.ROOT);
    return Currency.getAvailableCurrencies().stream()
        .filter(currency -> currency.getCurrencyCode().equals(normalised))
        .findFirst()
        .orElseThrow(() -> UnknownCurrencyException.forCode(code));
  }

  @Override
  public String toString() {
    return base.getCurrencyCode() + "/" + quote.getCurrencyCode();
  }
}
