package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

public sealed interface TurnRun {

  RunId runId();

  RunOutcome outcome();

  record Replied(RunId runId, CoachReply reply) implements TurnRun {

    @Override
    public RunOutcome outcome() {
      return reply.outcome();
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements TurnRun {}
}
