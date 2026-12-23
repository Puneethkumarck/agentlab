package com.agentlab.platform.slack;

import java.time.Duration;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class SlackUnavailableException extends RuntimeException {

  private final String method;
  private final String reason;
  private final boolean notTaken;
  private final transient @Nullable Duration retryAfter;

  private SlackUnavailableException(
      String method, String reason, boolean notTaken, @Nullable Duration retryAfter) {
    super("Slack is unavailable for " + method + ": " + reason);
    this.method = method;
    this.reason = reason;
    this.notTaken = notTaken;
    this.retryAfter = retryAfter;
  }

  private SlackUnavailableException(String method, Throwable cause) {
    super("Slack is unavailable for " + method, cause);
    this.method = method;
    this.reason = "";
    this.notTaken = false;
    this.retryAfter = null;
  }

  static SlackUnavailableException limited(
      String method, String error, @Nullable Duration retryAfter) {
    return new SlackUnavailableException(method, error, true, retryAfter);
  }

  static SlackUnavailableException failed(String method, String error) {
    return new SlackUnavailableException(method, error, false, null);
  }

  static SlackUnavailableException unanswered(String method, Throwable cause) {
    return new SlackUnavailableException(method, cause);
  }

  public String method() {
    return method;
  }

  public String reason() {
    return reason;
  }

  public boolean isNotTaken() {
    return notTaken;
  }

  public Optional<Duration> retryAfter() {
    return Optional.ofNullable(retryAfter);
  }
}
