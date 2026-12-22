package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.answer.AnswerRun;

import org.springframework.stereotype.Component;

@Component
class LangGraphLoop {

  AnswerRun answer(AnswerRunContext run) {
    throw new UnsupportedOperationException("Not built yet, run " + run.id());
  }
}
