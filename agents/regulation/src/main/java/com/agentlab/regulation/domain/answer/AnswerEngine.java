package com.agentlab.regulation.domain.answer;

import org.jspecify.annotations.Nullable;

public interface AnswerEngine {

  AnswerRun answer(Question question, @Nullable SavedRunId savedRunId);
}
