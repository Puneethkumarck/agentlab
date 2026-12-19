package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record EvalReport(String agent, String model, String loop, List<CaseResult> results) {

  private static final double P95 = 0.95;

  public EvalReport {
    results = List.copyOf(results);
  }

  public double passRate() {
    if (results.isEmpty()) {
      return 0;
    }
    return (double) results.stream().filter(CaseResult::passed).count() / results.size();
  }

  public BigDecimal meanCost() {
    if (results.isEmpty()) {
      return BigDecimal.ZERO;
    }
    return results.stream()
        .map(CaseResult::cost)
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP);
  }

  public Duration p95Latency() {
    if (results.isEmpty()) {
      return Duration.ZERO;
    }
    var latencies = results.stream().map(result -> result.run().latency()).sorted().toList();
    var rank = (int) Math.ceil(P95 * latencies.size());
    return latencies.get(rank - 1);
  }

  public Optional<Groundedness> groundedness() {
    var verdicts =
        results.stream()
            .map(CaseResult::judgement)
            .filter(Objects::nonNull)
            .map(judgement -> judgement.verdict().result())
            .toList();
    if (verdicts.isEmpty()) {
      return Optional.empty();
    }
    var passed = (int) verdicts.stream().filter(JudgeVerdict.Result.PASS::equals).count();
    return Optional.of(new Groundedness(passed, verdicts.size()));
  }

  public record Groundedness(int passed, int judged) {

    @Override
    public String toString() {
      return passed + "/" + judged;
    }
  }
}
