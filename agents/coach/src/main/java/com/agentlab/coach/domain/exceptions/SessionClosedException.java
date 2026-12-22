package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public class SessionClosedException extends RuntimeException {

  private SessionClosedException(String message) {
    super(message);
  }

  public static SessionClosedException of(UUID id) {
    return new SessionClosedException("The session %s is closed; open another one".formatted(id));
  }
}
