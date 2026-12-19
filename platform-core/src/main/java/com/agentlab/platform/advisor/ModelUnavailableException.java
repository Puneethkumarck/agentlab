package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunId;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

public class ModelUnavailableException extends RuntimeException {

  private final @Nullable RunId runId;

  private ModelUnavailableException(String message, @Nullable RunId runId, Throwable cause) {
    super(message, cause);
    this.runId = runId;
  }

  public static ModelUnavailableException afterFallback(@Nullable RunId runId, Throwable cause) {
    return new ModelUnavailableException(
        "The primary and the fallback model are unavailable for " + named(runId), runId, cause);
  }

  public static ModelUnavailableException ofScreening(@Nullable RunId runId, Throwable cause) {
    return new ModelUnavailableException(
        "The screening model is unavailable for " + named(runId), runId, cause);
  }

  private static String named(@Nullable RunId runId) {
    return runId == null ? "a call outside a run" : "run " + runId;
  }

  public Optional<RunId> runId() {
    return Optional.ofNullable(runId);
  }
}
