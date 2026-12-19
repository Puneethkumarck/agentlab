package com.agentlab.newsdesk.test.eval;

import java.util.List;

public final class DaysRefusedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private DaysRefusedException(String message) {
    super(message);
  }

  static DaysRefusedException withProblems(List<String> problems) {
    return new DaysRefusedException(
        "The eval did not start, its days have problems:\n" + String.join("\n", problems));
  }
}
