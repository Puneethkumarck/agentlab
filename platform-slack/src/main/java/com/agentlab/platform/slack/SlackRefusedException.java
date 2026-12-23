package com.agentlab.platform.slack;

public final class SlackRefusedException extends RuntimeException {

  private final String method;
  private final String reason;
  private final boolean saidBySlack;

  private SlackRefusedException(String method, String reason, boolean saidBySlack) {
    super("Slack refused " + method + ": " + reason);
    this.method = method;
    this.reason = reason;
    this.saidBySlack = saidBySlack;
  }

  static SlackRefusedException refused(String method, String error) {
    return new SlackRefusedException(method, error, true);
  }

  static SlackRefusedException status(String method, int status) {
    return new SlackRefusedException(method, "HTTP " + status, false);
  }

  public String method() {
    return method;
  }

  public String reason() {
    return reason;
  }

  public boolean isSaidBySlack() {
    return saidBySlack;
  }
}
