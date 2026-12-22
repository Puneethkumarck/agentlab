package com.agentlab.regulation.domain.search;

import java.util.List;

public record Embedding(List<Float> values) {

  public Embedding {
    values = List.copyOf(values);
  }
}
