package com.agentlab.repodesk.domain.exceptions;

import lombok.Getter;

import java.time.Duration;

import org.jspecify.annotations.Nullable;

@Getter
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

  public static SlackServerException of(String method, Throwable cause) {
    return new SlackServerException(method, cause);
  }

  public static SlackServerException of(
      String method, String error, @Nullable Duration retryAfter) {
    return new SlackServerException(method, error, retryAfter);
  }
}
