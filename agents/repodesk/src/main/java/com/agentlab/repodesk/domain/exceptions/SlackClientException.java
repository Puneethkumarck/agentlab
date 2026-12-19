package com.agentlab.repodesk.domain.exceptions;

public final class SlackClientException extends RuntimeException {

  private SlackClientException(String message) {
    super(message);
  }

  public static SlackClientException refused(String method, String error) {
    return new SlackClientException("Slack refused " + method + ": " + error);
  }
}
