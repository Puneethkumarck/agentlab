package com.agentlab.regulation.domain.answer;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.domain.corpus.ActDetails;

import java.util.List;

import org.jspecify.annotations.Nullable;

public sealed interface AnswerRun {

  RunId runId();

  RunOutcome outcome();

  record Answered(RunId runId, List<CitedClaim> claims, List<ActDetails> acts)
      implements AnswerRun {

    public Answered {
      claims = List.copyOf(claims);
      acts = List.copyOf(acts);
    }

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotFound(RunId runId, String missingPart, @Nullable String outsideAct)
      implements AnswerRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.NOT_FOUND;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements AnswerRun {}
}
