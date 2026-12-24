package com.agentlab.regulation.domain.exceptions;

import java.util.List;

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

  public static InvalidLookupException direction() {
    return new InvalidLookupException("direction must be out or into");
  }

  public static InvalidLookupException term() {
    return new InvalidLookupException("term must hold at least one word");
  }

  public static InvalidLookupException jurisdiction(List<String> held) {
    return new InvalidLookupException(
        "jurisdiction must be one of those held: %s; leave it out to search them all"
            .formatted(String.join(", ", held)));
  }

  public static InvalidLookupException part(String address, int parts) {
    return new InvalidLookupException("%s has the parts 1 to %d".formatted(address, parts));
  }
}
