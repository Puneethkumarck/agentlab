package com.agentlab.coach.domain.session;

import java.util.List;

public record Summary(String text, int lastTurn) {

  private static final int MAX_LENGTH = 4_000;

  public Summary {
    var problems = problems(text);
    if (!problems.isEmpty()) {
      throw new IllegalArgumentException(String.join(", ", problems));
    }
    if (lastTurn < 1) {
      throw new IllegalArgumentException("A summary covers at least one turn: " + lastTurn);
    }
  }

  public static List<String> problems(String text) {
    if (text.isBlank()) {
      return List.of("summary is blank");
    }
    return text.length() > MAX_LENGTH
        ? List.of("summary has %d characters; %d is the most".formatted(text.length(), MAX_LENGTH))
        : List.of();
  }
}
