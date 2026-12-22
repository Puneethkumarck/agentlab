package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public class TurnInProgressException extends RuntimeException {

  private TurnInProgressException(String message) {
    super(message);
  }

  public static TurnInProgressException of(UUID id) {
    return new TurnInProgressException(
        "Another turn of the session %s is running; wait for its reply".formatted(id));
  }
}
