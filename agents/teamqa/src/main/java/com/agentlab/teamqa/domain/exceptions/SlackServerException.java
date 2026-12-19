package com.agentlab.teamqa.domain.exceptions;

public final class SlackServerException extends InternalException {

  private SlackServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static SlackServerException of(String method, Throwable cause) {
    return new SlackServerException("Slack is unavailable for " + method, cause);
  }
}
