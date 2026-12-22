package com.agentlab.regulation.domain.answer;

import java.util.List;

public record FoundTerm(List<ShownText> definitions, List<String> similar) {

  public FoundTerm {
    definitions = List.copyOf(definitions);
    similar = List.copyOf(similar);
  }
}
