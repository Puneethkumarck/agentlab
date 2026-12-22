package com.agentlab.coach.api.model;

import lombok.Builder;

import java.util.List;

public record ProgressResponse(int dueQuestions, List<ConceptProgressResponse> concepts) {

  @Builder(toBuilder = true)
  public record ConceptProgressResponse(
      String id,
      String title,
      double mastery,
      String state,
      List<String> waitsFor,
      int dueQuestions) {}
}
