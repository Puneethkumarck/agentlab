package com.agentlab.coach.domain.mastery;

import java.util.List;

public record Progress(List<ConceptProgress> concepts) {

  public Progress {
    concepts = List.copyOf(concepts);
  }

  public int dueQuestions() {
    return concepts.stream().mapToInt(ConceptProgress::dueQuestions).sum();
  }
}
