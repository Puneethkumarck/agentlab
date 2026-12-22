package com.agentlab.coach.api.model;

import java.util.List;

public record ConceptsResponse(String course, List<ConceptSummary> concepts) {

  public record ConceptSummary(String id, String title, List<String> needs, int questions) {}
}
