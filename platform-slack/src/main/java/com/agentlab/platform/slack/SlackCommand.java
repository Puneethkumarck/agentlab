package com.agentlab.platform.slack;

public record SlackCommand(String name, String text, String channel, String replyAddress) {

  @Override
  public String toString() {
    return "SlackCommand[name=" + name + ", channel=" + channel + "]";
  }
}
