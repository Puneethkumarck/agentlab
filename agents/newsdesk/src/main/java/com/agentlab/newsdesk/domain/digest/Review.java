package com.agentlab.newsdesk.domain.digest;

import java.util.ArrayList;
import java.util.List;

public record Review(int score, List<String> changes) {

  private static final int LOWEST = 1;
  private static final int PERFECT = 10;

  public Review {
    changes = List.copyOf(changes);
  }

  public List<String> problems() {
    var problems = new ArrayList<String>();
    if (score < LOWEST || score > PERFECT) {
      problems.add("the score is %d; it goes from %d to %d".formatted(score, LOWEST, PERFECT));
    }
    if (score < PERFECT && changes.isEmpty()) {
      problems.add("a score below %d needs at least one change".formatted(PERFECT));
    }
    if (changes.stream().anyMatch(String::isBlank)) {
      problems.add("a change is blank");
    }
    return List.copyOf(problems);
  }
}
