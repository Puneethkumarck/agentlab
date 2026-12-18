package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record CaseResult(
    EvalCase evalCase, CaseRun run, List<String> failures, @Nullable Judgement judgement) {

  public CaseResult {
    failures = List.copyOf(failures);
  }

  public CaseResult(EvalCase evalCase, CaseRun run, List<String> failures) {
    this(evalCase, run, failures, null);
  }

  public BigDecimal cost() {
    return judgement == null ? run.cost() : run.cost().add(judgement.verdict().cost());
  }

  public boolean passed() {
    return failures.isEmpty();
  }

  public record Judgement(JudgeInput input, JudgeVerdict verdict) {}
}
