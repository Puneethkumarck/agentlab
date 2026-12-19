package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.platform.run.RunId;

public final class ModelServerException extends InternalException {

  private ModelServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ModelServerException forRun(RunId runId, Throwable cause) {
    return new ModelServerException("The model failed for run " + runId, cause);
  }
}
