package com.agentlab.coach.domain.turn;

import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import org.jspecify.annotations.Nullable;

public sealed interface TurnRun {

  RunId runId();

  RunOutcome outcome();

  record Replied(RunId runId, @Nullable Summary summary, CoachReply reply, MemoryDecision memories)
      implements TurnRun {

    @Override
    public RunOutcome outcome() {
      return reply.outcome();
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements TurnRun {}
}
