package com.agentlab.regulation.domain.answer;

import org.jspecify.annotations.Nullable;

public interface AnswerEngine {

  boolean savesRuns();

  String versions();

  AnswerRun answer(Question question, @Nullable SavedRunId savedRunId);

  AnswerRun goOn(Question question, SavedRunId savedRunId);

  AnswerRun branch(Question question, Branch branch);
}
