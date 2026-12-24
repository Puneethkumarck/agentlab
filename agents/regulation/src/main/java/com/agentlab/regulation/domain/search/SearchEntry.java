package com.agentlab.regulation.domain.search;

import java.util.List;

public record SearchEntry(String text, List<Embedding> embeddings) {

  public SearchEntry {
    embeddings = List.copyOf(embeddings);
  }
}
