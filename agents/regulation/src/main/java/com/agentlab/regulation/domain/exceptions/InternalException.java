package com.agentlab.regulation.domain.exceptions;

public abstract class InternalException extends RuntimeException {

  protected InternalException(String message, Throwable cause) {
    super(message, cause);
  }

  protected InternalException(String message) {
    super(message);
  }
}
