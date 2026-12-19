package com.agentlab.newsdesk.domain.digest;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

public sealed interface DigestRun {

  RunId runId();

  RunOutcome outcome();

  record Answered(RunId runId, Digest digest) implements DigestRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotFound(RunId runId) implements DigestRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.NOT_FOUND;
    }
  }

  record InvalidAnswer(RunId runId, String stage) implements DigestRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.INVALID_ANSWER;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements DigestRun {}
}
