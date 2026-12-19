package com.agentlab.repodesk.domain.answer;

import java.util.List;

public record OldPlans(String folder) {

  public boolean holdAll(List<Source> sources) {
    return !folder.isBlank() && sources.stream().allMatch(this::holds);
  }

  private boolean holds(Source source) {
    return source.path().equals(folder) || source.path().startsWith(folder + "/");
  }
}
