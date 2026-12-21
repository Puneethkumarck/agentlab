package com.agentlab.newsdesk.domain.digest;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import org.jspecify.annotations.Nullable;

public sealed interface DigestRun {

  RunId runId();

  RunOutcome outcome();

  sealed interface Storable extends DigestRun {}

  record Answered(RunId runId, Digest digest, @Nullable EditorVerdict editor) implements Storable {

    public Answered(RunId runId, Digest digest) {
      this(runId, digest, null);
    }

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotFound(RunId runId) implements Storable {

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
