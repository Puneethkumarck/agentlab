package com.agentlab.regulation.domain.answer;

import java.util.List;

public record Claim(String text, List<String> citations) {

  public Claim {
    citations = List.copyOf(citations);
  }
}
