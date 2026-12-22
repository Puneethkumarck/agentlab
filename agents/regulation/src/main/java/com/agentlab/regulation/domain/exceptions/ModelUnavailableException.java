package com.agentlab.regulation.domain.exceptions;

import com.agentlab.platform.run.RunId;

public class ModelUnavailableException extends RuntimeException {

  private final RunId runId;

  private ModelUnavailableException(String message, RunId runId, Throwable cause) {
    super(message, cause);
    this.runId = runId;
  }

  public static ModelUnavailableException forRun(RunId runId, Throwable cause) {
    return new ModelUnavailableException(
        "The primary and the fallback model are unavailable in run " + runId, runId, cause);
  }

  public RunId runId() {
    return runId;
  }
}
