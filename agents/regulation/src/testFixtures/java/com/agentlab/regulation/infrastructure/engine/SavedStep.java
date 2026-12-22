package com.agentlab.regulation.infrastructure.engine;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.Message;

public record SavedStep(
    String node,
    List<Message> added,
    int modelCalls,
    long tokensSoFar,
    long tokens,
    Reply reply,
    @Nullable String changedCall) {

  public enum Reply {
    IN_TIME,
    LATE,
    OF_THE_STEP_BEFORE
  }

  public SavedStep {
    added = List.copyOf(added);
  }
}
