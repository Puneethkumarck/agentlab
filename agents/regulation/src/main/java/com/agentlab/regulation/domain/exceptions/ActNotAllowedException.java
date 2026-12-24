package com.agentlab.regulation.domain.exceptions;

import java.util.List;

public class ActNotAllowedException extends RuntimeException {

  private ActNotAllowedException(String message) {
    super(message);
  }

  public static ActNotAllowedException jurisdiction(List<String> allowed) {
    return new ActNotAllowedException(
        "jurisdiction must be one of those this question is limited to: %s"
            .formatted(String.join(", ", allowed)));
  }

  public static ActNotAllowedException of(String address, List<String> allowed) {
    return new ActNotAllowedException(
        "%s is outside the acts this question is limited to: %s"
            .formatted(address, String.join(", ", allowed)));
  }
}
