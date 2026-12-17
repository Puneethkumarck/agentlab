package com.agentlab.research.domain.exceptions;

public class InvalidToolArgumentException extends RuntimeException {

  private InvalidToolArgumentException(String message) {
    super(message);
  }

  public static InvalidToolArgumentException blank(String argument) {
    return new InvalidToolArgumentException(argument + " must not be blank");
  }
}
