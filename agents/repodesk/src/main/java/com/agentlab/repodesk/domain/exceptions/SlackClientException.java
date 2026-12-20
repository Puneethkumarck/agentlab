package com.agentlab.repodesk.domain.exceptions;

public final class SlackClientException extends RuntimeException {

  private final boolean saidBySlack;

  private SlackClientException(String message, boolean saidBySlack) {
    super(message);
    this.saidBySlack = saidBySlack;
  }

  public static SlackClientException refused(String method, String error) {
    return new SlackClientException("Slack refused " + method + ": " + error, true);
  }

  public static SlackClientException status(String method, int status) {
    return new SlackClientException("Slack refused " + method + ": HTTP " + status, false);
  }

  public boolean isSaidBySlack() {
    return saidBySlack;
  }
}
