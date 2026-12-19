package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Question;

public record IncomingMessage(
    MessageRef message,
    Question question,
    boolean fromBot,
    boolean notice,
    boolean edited,
    boolean direct) {

  public boolean isNewFromAPersonInAChannel() {
    return !fromBot && !notice && !edited && !direct;
  }
}
