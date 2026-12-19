package com.agentlab.repodesk.domain.answer;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record Question(String text, @Nullable String askedBy, List<ThreadMessage> thread) {

  public Question {
    thread = List.copyOf(thread);
  }

  public static Question of(String text, @Nullable String askedBy) {
    return new Question(text, askedBy, List.of());
  }

  public Question inThread(List<ThreadMessage> earlier) {
    return new Question(text, askedBy, earlier);
  }

  public boolean isEmpty() {
    return text.isBlank();
  }
}
