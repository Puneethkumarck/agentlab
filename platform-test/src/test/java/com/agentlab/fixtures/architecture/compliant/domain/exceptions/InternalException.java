package com.agentlab.fixtures.architecture.compliant.domain.exceptions;

public abstract class InternalException extends RuntimeException {

  protected InternalException(String message) {
    super(message);
  }
}
