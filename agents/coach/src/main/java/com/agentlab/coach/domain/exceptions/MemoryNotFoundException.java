package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public final class MemoryNotFoundException extends RuntimeException {

  private MemoryNotFoundException(String message) {
    super(message);
  }

  public static MemoryNotFoundException of(UUID id) {
    return new MemoryNotFoundException("The learner has no memory " + id);
  }
}
