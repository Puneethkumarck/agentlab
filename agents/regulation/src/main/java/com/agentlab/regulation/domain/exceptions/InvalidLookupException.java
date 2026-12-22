package com.agentlab.regulation.domain.exceptions;

public class InvalidLookupException extends RuntimeException {

  private InvalidLookupException(String message) {
    super(message);
  }

  public static InvalidLookupException words(int maxChars) {
    return new InvalidLookupException(
        "words must hold 1 to %d characters and no NUL character".formatted(maxChars));
  }

  public static InvalidLookupException address() {
    return new InvalidLookupException(
        "address must be a provision's address as a tool returns it, such as act:12(3)(b)");
  }

  public static InvalidLookupException part(String address, int parts) {
    return new InvalidLookupException(
        "%s has the parts 1 to %d in this form".formatted(address, parts));
  }
}
