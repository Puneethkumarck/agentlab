package com.agentlab.research.domain.exceptions;

import java.time.LocalDate;

public class InvalidToolArgumentException extends RuntimeException {

  private InvalidToolArgumentException(String message) {
    super(message);
  }

  public static InvalidToolArgumentException blank(String argument) {
    return new InvalidToolArgumentException(argument + " must not be blank");
  }

  public static InvalidToolArgumentException invalidTitle(String title) {
    return new InvalidToolArgumentException(
        "\"%s\" is not a valid Wikipedia article title".formatted(title));
  }

  public static InvalidToolArgumentException dateOutOfRange(
      LocalDate date, LocalDate earliest, LocalDate latest) {
    return new InvalidToolArgumentException(
        "date %s is outside %s to %s".formatted(date, earliest, latest));
  }
}
