package com.agentlab.coach.domain.episode;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

public sealed interface EpisodeRun {

  RunId runId();

  RunOutcome outcome();

  record Written(RunId runId, Episode episode) implements EpisodeRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements EpisodeRun {}
}
