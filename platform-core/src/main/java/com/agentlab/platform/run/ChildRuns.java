package com.agentlab.platform.run;

import java.util.Optional;

public final class ChildRuns {

  private final RunContext parent;
  private final int maxSteps;
  private int notStarted;

  ChildRuns(RunContext parent, int count, int maxSteps) {
    this.parent = parent;
    this.maxSteps = maxSteps;
    this.notStarted = count;
  }

  public synchronized Optional<RunContext> start() {
    if (notStarted < 1) {
      throw new IllegalStateException("All child runs have started");
    }
    return parent.startChild(maxSteps, notStarted--);
  }

  public void end(RunContext child) {
    parent.endChild(child);
  }
}
