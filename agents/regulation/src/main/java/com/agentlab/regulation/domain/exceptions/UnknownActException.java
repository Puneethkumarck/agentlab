package com.agentlab.regulation.domain.exceptions;

import java.util.List;

public class UnknownActException extends RuntimeException {

  private UnknownActException(String message) {
    super(message);
  }

  public static UnknownActException of(List<String> unknown, List<String> held) {
    return new UnknownActException(
        "Not held: %s. The acts held are: %s"
            .formatted(String.join(", ", unknown), String.join(", ", held)));
  }
}
