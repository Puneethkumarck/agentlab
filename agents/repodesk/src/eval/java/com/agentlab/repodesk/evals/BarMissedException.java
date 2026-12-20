package com.agentlab.repodesk.evals;

import com.agentlab.repodesk.test.eval.AnswerBars.Bar;

import java.util.List;

final class BarMissedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private BarMissedException(String message) {
    super(message);
  }

  static BarMissedException of(List<Bar> missed) {
    return new BarMissedException(String.join(" | ", missed.stream().map(Bar::toString).toList()));
  }
}
