package com.agentlab.coach.domain.exceptions;

import java.util.Optional;
import java.util.UUID;

public class SessionAlreadyOpenException extends RuntimeException {

  private final Optional<UUID> open;

  private SessionAlreadyOpenException(String message, Optional<UUID> open) {
    super(message);
    this.open = open;
  }

  public static SessionAlreadyOpenException of(Optional<UUID> open) {
    return new SessionAlreadyOpenException(
        "The learner has an open session; go on with it or close it", open);
  }

  public Optional<UUID> open() {
    return open;
  }
}
