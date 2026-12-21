package com.agentlab.platform.checkpoint;

import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;

public record EarlierRun(RunId id, PaidUsage usage, int reusableStages) {

  public int stepsToRepeat() {
    return Math.max(usage.steps() - reusableStages, 0);
  }
}
