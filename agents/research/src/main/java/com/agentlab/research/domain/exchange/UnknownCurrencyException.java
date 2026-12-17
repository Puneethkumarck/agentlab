package com.agentlab.research.domain.exchange;

public class UnknownCurrencyException extends IllegalArgumentException {

  public UnknownCurrencyException(String code) {
    super(code + " is not an ISO 4217 currency code");
  }
}
