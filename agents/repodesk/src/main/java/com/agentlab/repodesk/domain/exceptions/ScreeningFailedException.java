package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.platform.run.RunId;

public final class ScreeningFailedException extends InternalException {

  private ScreeningFailedException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ScreeningFailedException of(RunId screening, Throwable cause) {
    return new ScreeningFailedException("Screening " + screening + " gave no decision", cause);
  }
}
