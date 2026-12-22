package com.agentlab.regulation.domain.search;

import java.util.List;

public record SearchQuery(String words, List<String> acts, int limit) {

  public static final int DEFAULT_LIMIT = 20;

  public SearchQuery {
    acts = List.copyOf(acts);
  }
}
