package com.agentlab.regulation.application.question;

import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestionHandler {

  private final ProvisionLookup lookup;
  private final AnswerEngine engine;

  public AnswerRun ask(Question question) {
    lookup.refuseUnknownActs(question.acts());
    return engine.answer(question);
  }
}
