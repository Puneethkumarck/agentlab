package com.agentlab.coach.domain.review;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

public sealed interface AnswerResult {

  RunId runId();

  RunOutcome outcome();

  record Reviewed(RunId runId, MarkedAnswer answer, boolean withHint, QuestionReviews reviews)
      implements AnswerResult {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotReviewed(RunId runId, RunOutcome outcome) implements AnswerResult {}
}
