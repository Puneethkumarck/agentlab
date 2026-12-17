package com.agentlab.research.domain.exceptions;

import com.agentlab.research.domain.exchange.CurrencyPair;

public class ExchangeRateNotFoundException extends RuntimeException {

  private ExchangeRateNotFoundException(String message) {
    super(message);
  }

  public static ExchangeRateNotFoundException forPair(CurrencyPair pair) {
    return new ExchangeRateNotFoundException("No exchange rate for " + pair);
  }
}
