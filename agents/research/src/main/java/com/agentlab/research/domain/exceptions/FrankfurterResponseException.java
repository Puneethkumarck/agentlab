package com.agentlab.research.domain.exceptions;

import com.agentlab.research.domain.exchange.CurrencyPair;

public class FrankfurterResponseException extends InternalException {

  private FrankfurterResponseException(String message) {
    super(message);
  }

  public static FrankfurterResponseException unexpectedResponse(CurrencyPair pair, String reason) {
    return new FrankfurterResponseException(
        "The exchange-rate service sent an unusable response for %s: %s".formatted(pair, reason));
  }
}
