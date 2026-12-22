package com.agentlab.regulation.domain.answer;

import java.util.Optional;

public interface SavedRunRepository {

  Optional<SavedRun> find(SavedRunId id);

  void begin(SavedRun run);

  void end(SavedRunId id, AnswerRun outcome);
}
