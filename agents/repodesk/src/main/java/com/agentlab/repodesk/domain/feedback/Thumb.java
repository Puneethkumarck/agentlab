package com.agentlab.repodesk.domain.feedback;

import java.util.Optional;

public enum Thumb {
  UP,
  DOWN;

  private static final String SKIN_TONE = "::";

  public static Optional<Thumb> of(String emoji) {
    return switch (emoji.split(SKIN_TONE, 2)[0]) {
      case "+1", "thumbsup" -> Optional.of(UP);
      case "-1", "thumbsdown" -> Optional.of(DOWN);
      default -> Optional.empty();
    };
  }
}
