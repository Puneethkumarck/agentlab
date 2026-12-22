package com.agentlab.regulation.domain.answer;

import java.util.Optional;

public interface SavedRunRepository {

  Optional<SavedRun> find(SavedRunId id);

  void begin(SavedRun run, RunHold hold);

  void takeOver(SavedRun run, RunHold hold);

  void end(RunHold hold, AnswerRun outcome);

  void free(RunHold hold);

  int deleteOlderThan(int days);
}
