package com.agentlab.teamqa.domain.exceptions;

public abstract class InternalException extends RuntimeException {

  protected InternalException(String message, Throwable cause) {
    super(message, cause);
  }
}
