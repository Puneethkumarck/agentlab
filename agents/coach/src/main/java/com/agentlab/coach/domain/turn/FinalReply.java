package com.agentlab.coach.domain.turn;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalReply(
    @Nullable String text, List<String> concepts, @Nullable String missingPart) {

  public FinalReply {
    text = text == null || text.isBlank() ? null : text.strip();
    concepts = List.copyOf(concepts);
    missingPart = missingPart == null || missingPart.isBlank() ? null : missingPart.strip();
  }
}
