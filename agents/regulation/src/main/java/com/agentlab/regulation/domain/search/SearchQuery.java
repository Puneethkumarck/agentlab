package com.agentlab.regulation.domain.search;

import java.util.List;

public record SearchQuery(String words, List<String> acts, int limit) {

  public SearchQuery {
    acts = List.copyOf(acts);
  }
}
