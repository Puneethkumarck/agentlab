package com.agentlab.regulation.domain.corpus;

import java.util.List;

public record Act(ActDetails details, List<Provision> provisions, ActStructure structure) {

  public Act {
    provisions = List.copyOf(provisions);
  }
}
