package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.platform.run.RunId;

public final class ModelUnavailableException extends InternalException {

  private ModelUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ModelUnavailableException forRun(RunId runId, Throwable cause) {
    return new ModelUnavailableException("No model is available for run " + runId, cause);
  }
}
