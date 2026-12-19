package com.agentlab.repodesk.domain.exceptions;

public final class InvalidToolArgumentException extends RuntimeException {

  private InvalidToolArgumentException(String message) {
    super(message);
  }

  public static InvalidToolArgumentException because(String problem) {
    return new InvalidToolArgumentException(problem);
  }
}
