package com.agentlab.research.domain.research;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.domain.report.ResearchReport;

import org.jspecify.annotations.Nullable;

public record ResearchResult(RunId runId, RunOutcome outcome, @Nullable ResearchReport report) {

  public static ResearchResult answered(RunId runId, ResearchReport report) {
    return new ResearchResult(runId, RunOutcome.ANSWERED, report);
  }

  public static ResearchResult invalidAnswer(RunId runId) {
    return new ResearchResult(runId, RunOutcome.INVALID_ANSWER, null);
  }
}
