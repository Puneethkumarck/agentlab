package com.agentlab.repodesk.domain.answer;

import org.jspecify.annotations.Nullable;

public record Question(String text, @Nullable String askedBy, @Nullable SlackThread thread) {

  public static Question of(String text, @Nullable String askedBy) {
    return new Question(text, askedBy, null);
  }

  public Question inThread(SlackThread earlier) {
    return new Question(text, askedBy, earlier);
  }

  public boolean mentions(String userId) {
    return MentionMark.isIn(text, userId);
  }

  public String withoutMentions() {
    return MentionMark.replaced(text, _ -> "").strip();
  }

  public boolean isEmpty() {
    return withoutMentions().isBlank();
  }
}
