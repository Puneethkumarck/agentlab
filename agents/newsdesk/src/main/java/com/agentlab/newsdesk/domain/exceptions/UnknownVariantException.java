package com.agentlab.newsdesk.domain.exceptions;

public class UnknownVariantException extends RuntimeException {

  private UnknownVariantException(String message) {
    super(message);
  }

  public static UnknownVariantException knowing(String variants) {
    return new UnknownVariantException("Unknown variant; the variants are: " + variants);
  }
}
