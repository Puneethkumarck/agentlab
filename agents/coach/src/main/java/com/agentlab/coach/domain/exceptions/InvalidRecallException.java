package com.agentlab.coach.domain.exceptions;

public class InvalidRecallException extends RuntimeException {

  private InvalidRecallException(String message) {
    super(message);
  }

  public static InvalidRecallException ofLength(int length, int most) {
    return new InvalidRecallException(
        "The query must have 1 to %d characters, and has %d".formatted(most, length));
  }
}
