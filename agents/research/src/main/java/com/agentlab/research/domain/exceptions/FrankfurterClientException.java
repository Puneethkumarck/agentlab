package com.agentlab.research.domain.exceptions;

import com.agentlab.research.domain.exchange.CurrencyPair;

public class FrankfurterClientException extends RuntimeException {

  private FrankfurterClientException(String message) {
    super(message);
  }

  public static FrankfurterClientException of(CurrencyPair pair, int status) {
    return new FrankfurterClientException(
        "The exchange-rate service rejected the request for %s with status %d"
            .formatted(pair, status));
  }
}
