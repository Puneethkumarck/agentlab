package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public final class TurnNotFoundException extends RuntimeException {

  private TurnNotFoundException(String message) {
    super(message);
  }

  public static TurnNotFoundException of(UUID session, int turn) {
    return new TurnNotFoundException("The session %s has no turn %d".formatted(session, turn));
  }
}
