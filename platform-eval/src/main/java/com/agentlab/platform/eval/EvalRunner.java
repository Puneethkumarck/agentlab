package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class EvalRunner {

  private static final List<Grader> GRADERS =
      Stream.<Grader>concat(Stream.of(AnswerGraders.values()), Stream.of(PathGraders.values()))
          .toList();

  public EvalReport run(EvalDataset dataset, EvalTarget target, String model, String loop) {
    var results = new ArrayList<CaseResult>();
    var spent = BigDecimal.ZERO;
    for (var evalCase : dataset.cases()) {
      var result = runCase(evalCase, target);
      results.add(result);
      spent = spent.add(result.run().cost());
      if (spent.compareTo(dataset.spendCapUsd()) > 0) {
        throw SpendCapExceededException.of(dataset, spent, results.size());
      }
    }
    return new EvalReport(dataset.agent(), model, loop, results);
  }

  private static CaseResult runCase(EvalCase evalCase, EvalTarget target) {
    var started = System.nanoTime();
    var run = target.run(evalCase);
    var timed = run.withLatency(Duration.ofNanos(System.nanoTime() - started));
    var failures =
        GRADERS.stream()
            .map(grader -> grader.failure(evalCase, timed))
            .flatMap(Optional::stream)
            .toList();
    return new CaseResult(evalCase, timed, failures);
  }
}
