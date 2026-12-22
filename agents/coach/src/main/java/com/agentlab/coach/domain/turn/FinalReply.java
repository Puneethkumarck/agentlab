package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.memory.Proposal;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalReply(
    @Nullable String text,
    List<String> concepts,
    @Nullable String missingPart,
    List<Proposal> proposals) {

  public FinalReply {
    text = text == null || text.isBlank() ? null : text.strip();
    concepts = List.copyOf(concepts);
    proposals = List.copyOf(proposals);
    missingPart = missingPart == null || missingPart.isBlank() ? null : missingPart.strip();
  }
}
