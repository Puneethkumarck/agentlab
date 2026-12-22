package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ToolLoop {

  private final LoopRequests requests;

  AnswerRun answer(AnswerRunContext run) {
    requests.toAsk(run, requests.firstMessages(run)).call().chatResponse();
    return run.outcome();
  }
}
