package com.agentlab.regulation.test.eval;

import java.util.Locale;
import java.util.Set;

public enum EvalVariant {
  SEARCH("search_provisions", 9);

  private final String firstLookup;
  private final int maxLookups;

  EvalVariant(String firstLookup, int maxLookups) {
    this.firstLookup = firstLookup;
    this.maxLookups = maxLookups;
  }

  Set<String> tools() {
    return switch (this) {
      case SEARCH -> Set.of("search_provisions", "read_provision");
    };
  }

  String firstLookup() {
    return firstLookup;
  }

  int maxLookups() {
    return maxLookups;
  }

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT).replace('_', '-');
  }
}
