package com.agentlab.research.domain.exchange;

public class ExchangeRateUnavailableException extends IllegalStateException {

  public ExchangeRateUnavailableException(CurrencyPair pair) {
    super("No exchange rate for " + pair);
  }
}
