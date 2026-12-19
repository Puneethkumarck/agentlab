package com.agentlab.teamqa.domain.exceptions;

public final class SlackCallException extends RuntimeException {

  private SlackCallException(String message) {
    super(message);
  }

  private SlackCallException(String message, Throwable cause) {
    super(message, cause);
  }

  public static SlackCallException refused(String method, String error) {
    return new SlackCallException("Slack refused " + method + ": " + error);
  }

  public static SlackCallException failed(String method, Throwable cause) {
    return new SlackCallException("Slack did not answer " + method, cause);
  }
}
