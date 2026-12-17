package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunId;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

/** Both the primary and the fallback model failed with a transient error after their retries. */
public class ModelUnavailableException extends RuntimeException {

  private final @Nullable RunId runId;

  private ModelUnavailableException(String message, @Nullable RunId runId, Throwable cause) {
    super(message, cause);
    this.runId = runId;
  }

  public static ModelUnavailableException afterFallback(@Nullable RunId runId, Throwable cause) {
    var run = runId == null ? "a call outside a run" : "run " + runId;
    return new ModelUnavailableException(
        "The primary and the fallback model are unavailable for " + run, runId, cause);
  }

  public Optional<RunId> runId() {
    return Optional.ofNullable(runId);
  }
}
