package com.agentlab.platform.stage;

import com.agentlab.platform.run.RunOutcome;

import java.util.List;

public sealed interface StageReply<T> {

  record Valid<T>(T value) implements StageReply<T> {}

  record Invalid<T>(List<String> problems) implements StageReply<T> {

    public Invalid {
      problems = List.copyOf(problems);
    }
  }

  record Stopped<T>(RunOutcome outcome) implements StageReply<T> {}
}
