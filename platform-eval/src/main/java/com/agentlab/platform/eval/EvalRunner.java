package com.agentlab.platform.eval;

import com.agentlab.platform.run.TokenUsage;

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
    for (var evalCase : dataset.cases()) {
      results.add(runCase(evalCase, target));
    }
    return new EvalReport(dataset.agent(), model, loop, results);
  }

  private static CaseResult runCase(EvalCase evalCase, EvalTarget target) {
    var started = System.nanoTime();
    CaseRun run;
    try {
      run = target.run(evalCase);
    } catch (RuntimeException e) {
      var failed = errored(Duration.ofNanos(System.nanoTime() - started));
      return new CaseResult(evalCase, failed, List.of("error: " + e.getMessage()));
    }
    var timed = run.withLatency(Duration.ofNanos(System.nanoTime() - started));
    var failures =
        GRADERS.stream()
            .map(grader -> grader.failure(evalCase, timed))
            .flatMap(Optional::stream)
            .toList();
    return new CaseResult(evalCase, timed, failures);
  }

  private static CaseRun errored(Duration latency) {
    return new CaseRun(
        "ERROR",
        null,
        List.of(),
        0,
        List.of(),
        List.of(),
        TokenUsage.NONE,
        BigDecimal.ZERO,
        latency);
  }
}
