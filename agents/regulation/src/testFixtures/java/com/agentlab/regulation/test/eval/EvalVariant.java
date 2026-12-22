package com.agentlab.regulation.test.eval;

import java.util.Locale;
import java.util.Set;

public enum EvalVariant {
  SEARCH("search_provisions");

  private final String firstLookup;

  EvalVariant(String firstLookup) {
    this.firstLookup = firstLookup;
  }

  Set<String> tools() {
    return switch (this) {
      case SEARCH -> Set.of("search_provisions", "read_provision");
    };
  }

  String firstLookup() {
    return firstLookup;
  }

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT).replace('_', '-');
  }
}
