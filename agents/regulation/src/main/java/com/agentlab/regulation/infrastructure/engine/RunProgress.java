package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedLoop;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.GivenSoFar;

import org.jspecify.annotations.Nullable;

record RunProgress(
    RunId runId,
    SavedLoop used,
    GivenSoFar given,
    @Nullable FinalAnswer answer,
    boolean repairUsed,
    int answeredInStep) {

  RunProgress beforeTheCallOf(RunProgress earlier) {
    var before = earlier.used;
    return new RunProgress(
        runId,
        new SavedLoop(
            before.steps(),
            before.tokens(),
            before.lastStep(),
            used.onFallbackModel(),
            used.fallbackThinking()),
        given,
        answer,
        repairUsed,
        answeredInStep);
  }
}
