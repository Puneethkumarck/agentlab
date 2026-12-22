package com.agentlab.coach.domain.session;

import com.agentlab.coach.domain.exceptions.SessionClosedException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;

import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record SessionState(UUID id, @Nullable Instant closedAt, @Nullable Instant heldUntil) {

  public void requireTurnPossible(Instant now) {
    if (closedAt != null) {
      throw SessionClosedException.of(id);
    }
    requireNotHeld(now);
  }

  public boolean needsClosing(Instant now) {
    if (closedAt != null) {
      return false;
    }
    requireNotHeld(now);
    return true;
  }

  private void requireNotHeld(Instant now) {
    if (heldUntil != null && heldUntil.isAfter(now)) {
      throw TurnInProgressException.of(id);
    }
  }
}
