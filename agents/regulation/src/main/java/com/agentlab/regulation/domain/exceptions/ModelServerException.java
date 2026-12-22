package com.agentlab.regulation.domain.exceptions;

import com.agentlab.platform.run.RunId;

public class ModelServerException extends InternalException {

  private ModelServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ModelServerException forRun(RunId runId, Throwable cause) {
    return new ModelServerException("The model call failed in run " + runId, cause);
  }
}
