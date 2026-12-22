package com.agentlab.coach.infrastructure.engine;

import lombok.Builder;

import java.util.List;

public record ProgressToolResult(int dueQuestions, List<ConceptResult> concepts) {

  @Builder(toBuilder = true)
  public record ConceptResult(
      String id, String state, int masteryPercent, List<String> waitsFor, int dueQuestions) {}
}
