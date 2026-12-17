package com.agentlab.research.domain.report;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswer(String answer, List<Citation> citations, @Nullable String missingPart) {

  public FinalAnswer {
    missingPart = missingPart == null || missingPart.isBlank() ? null : missingPart.strip();
  }

  public FinalAnswer(String answer, List<Citation> citations) {
    this(answer, citations, null);
  }

  public static FinalAnswer notAnswerable(String missingPart) {
    return new FinalAnswer("", List.of(), missingPart);
  }

  public boolean isNotAnswerable() {
    return missingPart != null;
  }
}
