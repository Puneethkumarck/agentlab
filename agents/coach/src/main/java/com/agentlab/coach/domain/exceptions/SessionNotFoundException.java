package com.agentlab.coach.domain.exceptions;

import java.util.UUID;

public class SessionNotFoundException extends RuntimeException {

  private SessionNotFoundException(String message) {
    super(message);
  }

  public static SessionNotFoundException of(UUID id) {
    return new SessionNotFoundException("The learner has no session " + id);
  }
}
