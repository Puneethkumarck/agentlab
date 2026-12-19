package com.agentlab.teamqa.test.slack;

public record SlackAction(Kind kind, String target, String value) {

  public enum Kind {
    ACKNOWLEDGED,
    REACTED,
    UNREACTED,
    REPLIED
  }

  public static SlackAction acknowledged(String envelopeId) {
    return new SlackAction(Kind.ACKNOWLEDGED, envelopeId, "");
  }

  public static SlackAction reacted(String message, String emoji) {
    return new SlackAction(Kind.REACTED, message, emoji);
  }

  public static SlackAction unreacted(String message, String emoji) {
    return new SlackAction(Kind.UNREACTED, message, emoji);
  }

  public static SlackAction replied(String thread, String text) {
    return new SlackAction(Kind.REPLIED, thread, text);
  }
}
