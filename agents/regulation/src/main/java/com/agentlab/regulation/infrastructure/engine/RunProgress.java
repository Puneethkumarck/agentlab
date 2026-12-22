package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedLoop;
import com.agentlab.platform.run.Step;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.GivenSoFar;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.part.MessagePart;

record RunProgress(
    RunId runId,
    Used used,
    GivenSoFar given,
    @Nullable FinalAnswer answer,
    boolean repairUsed,
    int answeredInStep) {

  record Used(
      int steps,
      long tokens,
      @Nullable Step lastStep,
      boolean onFallbackModel,
      List<MessagePart> fallbackThinking) {

    Used {
      fallbackThinking = List.copyOf(fallbackThinking);
    }

    static Used of(SavedLoop loop) {
      return new Used(
          loop.steps(),
          loop.tokens(),
          loop.lastStep(),
          loop.onFallbackModel(),
          loop.fallbackThinking().stream().map(MessagePart.class::cast).toList());
    }

    SavedLoop toLoop() {
      return new SavedLoop(steps, tokens, lastStep, onFallbackModel, fallbackThinking);
    }

    Used onTheModelOf(Used later) {
      return new Used(steps, tokens, lastStep, later.onFallbackModel, later.fallbackThinking);
    }
  }

  RunProgress beforeTheCallOf(RunProgress earlier) {
    return new RunProgress(
        runId, earlier.used.onTheModelOf(used), given, answer, repairUsed, answeredInStep);
  }
}
