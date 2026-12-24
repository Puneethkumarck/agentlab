package com.agentlab.regulation.evals;

import com.agentlab.regulation.test.eval.AnswerEval;
import com.agentlab.regulation.test.eval.ReportArguments;

import java.nio.file.Path;
import java.util.List;

public final class ReportRuns {

  private ReportRuns() {}

  public static void main(String[] args) {
    var arguments = ReportArguments.parse(List.of(args));
    new AnswerEval(Path.of("evals"), Path.of("corpus"))
        .report(arguments.before(), arguments.after(), arguments.file());
  }
}
