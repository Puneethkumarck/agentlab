package com.agentlab.repodesk.domain.channel;

public record Mention(MessageRef message, boolean fromBot, boolean edited, boolean direct) {

  public boolean isForTheAgent() {
    return !fromBot && !edited && !direct;
  }
}
