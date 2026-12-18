package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public final class EvalRunner {

  private final @Nullable Judge judge;

  public EvalRunner() {
    this(null);
  }

  public EvalRunner(@Nullable Judge judge) {
    this.judge = judge;
  }

  private static final List<Grader> GRADERS =
      Stream.<Grader>concat(Stream.of(AnswerGraders.values()), Stream.of(PathGraders.values()))
          .toList();

  public EvalReport run(EvalDataset dataset, EvalTarget target, String model, String loop) {
    var results = new ArrayList<CaseResult>();
    var spent = BigDecimal.ZERO;
    for (var evalCase : dataset.cases()) {
      var result = runCase(evalCase, target);
      results.add(result);
      spent = spent.add(result.cost());
      if (spent.compareTo(dataset.costCapUsd()) > 0) {
        throw CostCapExceededException.of(dataset, spent, results.size());
      }
    }
    return new EvalReport(dataset.agent(), model, loop, results);
  }

  private CaseResult runCase(EvalCase evalCase, EvalTarget target) {
    var started = System.nanoTime();
    var run = target.run(evalCase);
    var timed = run.withLatency(Duration.ofNanos(System.nanoTime() - started));
    var failures =
        GRADERS.stream()
            .map(grader -> grader.failure(evalCase, timed))
            .flatMap(Optional::stream)
            .toList();
    return new CaseResult(evalCase, timed, failures, judged(timed));
  }

  private CaseResult.@Nullable Judgement judged(CaseRun run) {
    if (judge == null || !run.answered()) {
      return null;
    }
    var input = new JudgeInput(run.answer() == null ? "" : run.answer(), cited(run));
    try {
      return new CaseResult.Judgement(input, judge.judge(input));
    } catch (RuntimeException e) {
      return new CaseResult.Judgement(
          input,
          new JudgeVerdict(
              JudgeVerdict.Result.ERROR,
              "judge failed: %s: %s".formatted(e.getClass().getSimpleName(), e.getMessage()),
              judge.promptVersion(),
              BigDecimal.ZERO));
    }
  }

  private static List<SourceEvidence> cited(CaseRun run) {
    return run.citations().stream()
        .distinct()
        .flatMap(citation ->
            run.sources().stream().filter(source -> source.index() == citation).limit(1))
        .toList();
  }
}
