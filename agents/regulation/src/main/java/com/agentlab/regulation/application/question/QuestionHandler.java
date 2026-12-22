package com.agentlab.regulation.application.question;

import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestionHandler {

  private final ProvisionLookup lookup;
  private final AnswerEngine engine;

  public AnswerRun ask(Question question, @Nullable SavedRunId savedRunId) {
    lookup.refuseUnknownActs(question.acts());
    return engine.answer(question, savedRunId);
  }
}
