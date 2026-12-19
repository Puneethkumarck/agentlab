package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

public record CaseResult(
    EvalCase evalCase,
    CaseRun run,
    List<String> failures,
    @Nullable Judgement judgement,
    Map<String, Double> metrics,
    @Nullable ModelSwitch modelSwitch) {

  public CaseResult {
    failures = List.copyOf(failures);
    metrics = Map.copyOf(metrics);
  }

  public CaseResult(
      EvalCase evalCase, CaseRun run, List<String> failures, @Nullable Judgement judgement) {
    this(evalCase, run, failures, judgement, Map.of(), null);
  }

  public CaseResult(EvalCase evalCase, CaseRun run, List<String> failures) {
    this(evalCase, run, failures, null);
  }

  public BigDecimal cost() {
    return judgement == null ? run.cost() : run.cost().add(judgement.verdict().cost());
  }

  public BigDecimal spent() {
    return modelSwitch == null ? cost() : cost().add(modelSwitch.droppedCost());
  }

  public boolean passed() {
    return failures.isEmpty();
  }

  public record Judgement(JudgeInput input, JudgeVerdict verdict) {}

  public record ModelSwitch(Outcome outcome, BigDecimal droppedCost) {

    public enum Outcome {
      RERUN,
      SWITCHED_AGAIN,
      NOT_RERUN
    }
  }
}
