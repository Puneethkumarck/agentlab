package com.agentlab.repodesk.domain.answer;

import java.util.List;

public record SlackThread(String agentId, List<ThreadMessage> messages) {

  public SlackThread {
    messages = List.copyOf(messages);
  }
}
