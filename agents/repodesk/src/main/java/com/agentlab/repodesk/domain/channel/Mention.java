package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Question;

public record Mention(
    MessageRef message, Question question, boolean fromBot, boolean edited, boolean direct) {

  public boolean isForTheAgent() {
    return !fromBot && !edited && !direct;
  }
}
