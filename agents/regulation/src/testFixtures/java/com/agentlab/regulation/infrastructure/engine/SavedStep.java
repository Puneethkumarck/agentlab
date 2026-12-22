package com.agentlab.regulation.infrastructure.engine;

import java.util.List;

import org.springframework.ai.chat.messages.Message;

public record SavedStep(
    String node,
    List<Message> added,
    int modelCalls,
    long tokensSoFar,
    long tokens,
    boolean isLate) {

  public SavedStep {
    added = List.copyOf(added);
  }
}
