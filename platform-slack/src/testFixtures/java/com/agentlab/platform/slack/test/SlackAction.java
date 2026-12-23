package com.agentlab.platform.slack.test;

public record SlackAction(Kind kind, String channel, String target, String value) {

  public enum Kind {
    ACKNOWLEDGED,
    NOTED,
    TOLD,
    REACTED,
    UNREACTED,
    REPLIED,
    PICTURED
  }

  public static SlackAction acknowledged(String envelopeId) {
    return new SlackAction(Kind.ACKNOWLEDGED, "", envelopeId, "");
  }

  public static SlackAction noted(String envelopeId, String text) {
    return new SlackAction(Kind.NOTED, "", envelopeId, text);
  }

  public static SlackAction told(String text) {
    return new SlackAction(Kind.TOLD, "", "", text);
  }

  public static SlackAction reacted(String channel, String message, String emoji) {
    return new SlackAction(Kind.REACTED, channel, message, emoji);
  }

  public static SlackAction unreacted(String channel, String message, String emoji) {
    return new SlackAction(Kind.UNREACTED, channel, message, emoji);
  }

  public static SlackAction pictured(String channel, String thread, String description) {
    return new SlackAction(Kind.PICTURED, channel, thread, description);
  }

  public static SlackAction announced(String channel, String text) {
    return replied(channel, "", text);
  }

  public static SlackAction replied(String channel, String thread, String text) {
    return new SlackAction(Kind.REPLIED, channel, thread, text);
  }
}
