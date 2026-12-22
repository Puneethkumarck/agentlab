package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class MemoryCheckStage {

  private final ChildStage memoryCheckCall;
  private final CoachPrompts prompts;

  MemoryDecision check(RunContext run, MemoryDecision decision) {
    var memories = decision.remembered();
    if (memories.isEmpty()) {
      return decision;
    }
    var numbers = IntStream.rangeClosed(1, memories.size()).boxed().toList();
    var output =
        StageOutput.of(
            "memory-check", MemoryCheckReply.class, reply -> reply.problems(memories.size()));
    return memoryCheckCall
        .call(run, prompts.memoryCheck(memories), new StageInput("proposals", numbers), output)
        .map(reply -> decision.checked(reply.inOrder()))
        .orElseGet(decision::unchecked);
  }
}
