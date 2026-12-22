package com.agentlab.regulation.domain.answer;

import java.util.List;

public record Question(String text, List<String> acts) {

  public Question {
    acts = List.copyOf(acts);
  }

  public boolean mayUse(String act) {
    return acts.isEmpty() || acts.contains(act);
  }
}
