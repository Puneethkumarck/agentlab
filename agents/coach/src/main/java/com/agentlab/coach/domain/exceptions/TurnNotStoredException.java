package com.agentlab.coach.domain.exceptions;

import com.agentlab.coach.domain.session.HeldSession;

public class TurnNotStoredException extends InternalException {

  private TurnNotStoredException(String message) {
    super(message);
  }

  public static TurnNotStoredException holdLost(HeldSession held) {
    return new TurnNotStoredException(
        "Run %s no longer holds the session %s".formatted(held.runId(), held.session().id()));
  }

  public static TurnNotStoredException logChanged(HeldSession held) {
    return new TurnNotStoredException(
        "The log of session %s changed during run %s".formatted(held.session().id(), held.runId()));
  }
}
