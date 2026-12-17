package com.agentlab.research.domain.exceptions;

import com.agentlab.research.domain.exchange.CurrencyPair;

public class FrankfurterServerException extends InternalException {

  private FrankfurterServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static FrankfurterServerException of(CurrencyPair pair, Throwable cause) {
    return new FrankfurterServerException(
        "The exchange-rate service is unavailable for " + pair, cause);
  }
}
