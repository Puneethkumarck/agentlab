package com.agentlab.platform.eval;

import java.util.List;

public record JudgeInput(String answer, List<SourceEvidence> sources) {

  public JudgeInput {
    sources = List.copyOf(sources);
  }
}
