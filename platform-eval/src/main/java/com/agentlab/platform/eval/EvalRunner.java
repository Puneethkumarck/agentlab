package com.agentlab.platform.eval;

import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public final class EvalRunner {

  private static final List<Grader> BUILT_IN_GRADERS =
      Stream.<Grader>concat(Stream.of(AnswerGraders.values()), Stream.of(PathGraders.values()))
          .toList();

  private final List<Grader> graders;
  private final @Nullable Judge judge;
  private final @Nullable FallbackRerun rerun;

  public EvalRunner() {
    this(null);
  }

  public EvalRunner(@Nullable Judge judge) {
    this(BUILT_IN_GRADERS, judge, null);
  }

  public EvalRunner(
      List<? extends Grader> graders, @Nullable Judge judge, @Nullable FallbackRerun rerun) {
    if (graders.isEmpty()) {
      throw new IllegalArgumentException("An eval runner needs at least one grader");
    }
    this.graders = List.copyOf(graders);
    this.judge = judge;
    this.rerun = rerun;
  }

  public EvalReport run(EvalDataset dataset, EvalTarget target, String model, String loop) {
    return run(dataset, target, model, loop, ignored -> {});
  }

  public EvalReport run(
      EvalDataset dataset,
      EvalTarget target,
      String model,
      String loop,
      Consumer<CaseResult> onCaseEnd) {
    var results = new ArrayList<CaseResult>();
    var spent = BigDecimal.ZERO;
    for (var evalCase : dataset.cases()) {
      var result = runCase(evalCase, target, dataset.costCapUsd().subtract(spent));
      results.add(result);
      onCaseEnd.accept(result);
      spent = spent.add(result.spent());
      if (spent.compareTo(dataset.costCapUsd()) > 0) {
        throw CostCapExceededException.of(dataset, spent, results.size());
      }
    }
    return new EvalReport(dataset.agent(), model, loop, results);
  }

  private CaseResult runCase(EvalCase evalCase, EvalTarget target, BigDecimal left) {
    var first = timedRun(evalCase, target);
    if (rerun == null || !rerun.switched(first)) {
      return graded(evalCase, first, null);
    }
    if (first.cost().compareTo(left) > 0 || !rerun.primaryReady()) {
      return graded(evalCase, first, new ModelSwitch(Status.NOT_RERUN, BigDecimal.ZERO));
    }
    var second = timedRun(evalCase, target);
    var status = rerun.switched(second) ? Status.SWITCHED_AGAIN : Status.RERUN;
    return graded(evalCase, second, new ModelSwitch(status, first.cost()));
  }

  private static CaseRun timedRun(EvalCase evalCase, EvalTarget target) {
    var started = System.nanoTime();
    var run = target.run(evalCase);
    return run.withLatency(Duration.ofNanos(System.nanoTime() - started));
  }

  private CaseResult graded(EvalCase evalCase, CaseRun run, @Nullable ModelSwitch modelSwitch) {
    var failures =
        graders.stream()
            .map(grader -> grader.failure(evalCase, run))
            .flatMap(Optional::stream)
            .toList();
    var metrics = metrics(evalCase, run);
    return new CaseResult(evalCase, run, failures, judged(run), metrics, modelSwitch);
  }

  private Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    var metrics = new HashMap<String, Double>();
    for (var grader : graders) {
      grader
          .metrics(evalCase, run)
          .forEach((name, value) -> {
            if (metrics.putIfAbsent(name, value) != null) {
              throw new IllegalStateException(
                  "Eval case %s: two graders give the metric %s".formatted(evalCase.id(), name));
            }
          });
    }
    return metrics;
  }

  private CaseResult.@Nullable Judgement judged(CaseRun run) {
    if (judge == null || !run.answered()) {
      return null;
    }
    var input = new JudgeInput(run.answer() == null ? "" : run.answer(), cited(run));
    if (run.models().contains(judge.model())) {
      return new CaseResult.Judgement(
          input,
          error(
              "not judged: the judge's own model %s wrote part of the answer (AG-E6)"
                  .formatted(judge.model())));
    }
    try {
      return new CaseResult.Judgement(input, judge.judge(input));
    } catch (RuntimeException e) {
      return new CaseResult.Judgement(
          input,
          error("judge failed: %s: %s".formatted(e.getClass().getSimpleName(), e.getMessage())));
    }
  }

  private JudgeVerdict error(String reason) {
    return new JudgeVerdict(
        JudgeVerdict.Result.ERROR,
        reason,
        Objects.requireNonNull(judge).promptVersion(),
        BigDecimal.ZERO);
  }

  private static List<SourceEvidence> cited(CaseRun run) {
    return run.citations().stream()
        .distinct()
        .flatMap(citation ->
            run.sources().stream().filter(source -> source.index() == citation).limit(1))
        .toList();
  }
}
