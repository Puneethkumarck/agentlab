package com.agentlab.repodesk.domain.exceptions;

public final class SlackServerException extends InternalException {

  private SlackServerException(String method, Throwable cause) {
    super("Slack is unavailable for " + method, cause);
  }

  private SlackServerException(String method, String error) {
    super("Slack is unavailable for " + method + ": " + error);
  }

  public static SlackServerException of(String method, Throwable cause) {
    return new SlackServerException(method, cause);
  }

  public static SlackServerException of(String method, String error) {
    return new SlackServerException(method, error);
  }
}
