package com.agentlab.regulation.test.eval;

import java.util.List;

public record CheckedReference(
    String from, int position, String words, List<String> names, List<String> firstReadAs) {

  public CheckedReference {
    names = List.copyOf(names);
    firstReadAs = firstReadAs == null ? List.of() : List.copyOf(firstReadAs);
  }

  public Mention mention() {
    return new Mention(from, position, words);
  }
}
