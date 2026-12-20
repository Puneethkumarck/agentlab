package com.agentlab.repodesk.domain.answer;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswer(
    @Nullable AnswerKind kind,
    String plain,
    String details,
    @Nullable AnswerTable table,
    @Nullable Diagram diagram,
    List<Integer> sources,
    @Nullable String missingPart) {

  public FinalAnswer {
    missingPart = missingPart == null || missingPart.isBlank() ? null : missingPart.strip();
  }
}
