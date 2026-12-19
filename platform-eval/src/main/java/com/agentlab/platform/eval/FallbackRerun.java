package com.agentlab.platform.eval;

import java.time.Duration;

public record FallbackRerun(String fallbackModel, PrimaryModel primary, Duration maxWait) {

  public FallbackRerun {
    if (fallbackModel.isBlank()) {
      throw new IllegalArgumentException("A rerun needs the fallback model's ID");
    }
    if (maxWait.isNegative()) {
      throw new IllegalArgumentException("The longest wait is negative: " + maxWait);
    }
  }

  boolean switched(CaseRun run) {
    return run.models().contains(fallbackModel);
  }

  boolean primaryReady() {
    return primary.awaitClosedCircuit(maxWait);
  }
}
