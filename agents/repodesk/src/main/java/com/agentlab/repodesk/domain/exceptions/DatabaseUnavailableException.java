package com.agentlab.repodesk.domain.exceptions;

public final class DatabaseUnavailableException extends InternalException {

  private DatabaseUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static DatabaseUnavailableException of(Throwable cause) {
    return new DatabaseUnavailableException("The database did not do what was asked", cause);
  }
}
