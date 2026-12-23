package com.agentlab.regulation.domain.exceptions;

public class LawsNotLoadedException extends RuntimeException {

  private LawsNotLoadedException(String message) {
    super(message);
  }

  public static LawsNotLoadedException of() {
    return new LawsNotLoadedException("The laws are still being loaded; try again shortly");
  }
}
