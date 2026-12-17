package com.agentlab.research.domain.exceptions;

public class UnknownCurrencyException extends RuntimeException {

  private UnknownCurrencyException(String message) {
    super(message);
  }

  public static UnknownCurrencyException forCode(String code) {
    return new UnknownCurrencyException(code + " is not an ISO 4217 currency code");
  }
}
