package com.agentlab.regulation.domain.answer;

import java.util.List;

public record CitedClaim(String text, List<Citation> citations) {

  public CitedClaim {
    citations = List.copyOf(citations);
  }
}
