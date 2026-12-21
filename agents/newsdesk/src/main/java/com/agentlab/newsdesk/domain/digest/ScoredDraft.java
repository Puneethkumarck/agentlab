package com.agentlab.newsdesk.domain.digest;

import java.util.Comparator;
import java.util.List;

public record ScoredDraft(DraftDigest draft, int score) {

  public static ScoredDraft best(List<ScoredDraft> oldestFirst) {
    return oldestFirst.reversed().stream()
        .sorted(Comparator.comparingInt(ScoredDraft::score).reversed())
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("No draft was scored"));
  }
}
