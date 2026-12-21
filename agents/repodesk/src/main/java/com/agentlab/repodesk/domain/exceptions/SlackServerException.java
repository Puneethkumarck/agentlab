package com.agentlab.repodesk.domain.exceptions;

import java.time.Duration;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class SlackServerException extends InternalException {

  private final transient @Nullable Duration retryAfter;

  private SlackServerException(String method, Throwable cause) {
    super("Slack is unavailable for " + method, cause);
    this.retryAfter = null;
  }

  private SlackServerException(String method, String error, @Nullable Duration retryAfter) {
    super("Slack is unavailable for " + method + ": " + error);
    this.retryAfter = retryAfter;
  }

  public Optional<Duration> retryAfter() {
    return Optional.ofNullable(retryAfter);
  }

  public static SlackServerException of(String method, Throwable cause) {
    return new SlackServerException(method, cause);
  }

  public static SlackServerException of(
      String method, String error, @Nullable Duration retryAfter) {
    return new SlackServerException(method, error, retryAfter);
  }
}
