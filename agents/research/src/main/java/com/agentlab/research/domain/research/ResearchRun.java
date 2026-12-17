package com.agentlab.research.domain.research;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.domain.report.ResearchReport;

public sealed interface ResearchRun {

  RunId runId();

  RunOutcome outcome();

  record Answered(RunId runId, ResearchReport report) implements ResearchRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotFound(RunId runId, String missingPart) implements ResearchRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.NOT_FOUND;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements ResearchRun {}

  record InvalidAnswer(RunId runId) implements ResearchRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.INVALID_ANSWER;
    }
  }
}
