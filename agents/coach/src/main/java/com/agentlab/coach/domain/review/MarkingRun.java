package com.agentlab.coach.domain.review;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

public sealed interface MarkingRun {

  RunId runId();

  RunOutcome outcome();

  record Marked(RunId runId, MarkedAnswer answer) implements MarkingRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements MarkingRun {}
}
