package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public class SessionAlreadyOpenException extends RuntimeException {

  private final UUID open;

  private SessionAlreadyOpenException(String message, UUID open) {
    super(message);
    this.open = open;
  }

  public static SessionAlreadyOpenException of(UUID open) {
    return new SessionAlreadyOpenException(
        "The learner has an open session; go on with it or close it", open);
  }

  public UUID open() {
    return open;
  }
}
