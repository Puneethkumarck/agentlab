package com.agentlab.coach.domain.episode;

import java.util.List;

public record Embedding(List<Float> values) {

  public Embedding {
    values = List.copyOf(values);
  }
}
