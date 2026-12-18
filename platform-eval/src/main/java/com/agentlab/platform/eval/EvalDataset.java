package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record EvalDataset(
    String agent,
    double threshold,
    BigDecimal costCapUsd,
    Gate gate,
    @Nullable JudgeSettings judge,
    List<EvalCase> cases) {

  public EvalDataset {
    cases = List.copyOf(cases);
  }

  public EvalDataset(
      String agent, double threshold, BigDecimal costCapUsd, Gate gate, List<EvalCase> cases) {
    this(agent, threshold, costCapUsd, gate, null, cases);
  }

  public record Gate(String model, String loop) {

    public boolean appliesTo(String model, String loop) {
      return this.model.equals(model) && this.loop.equalsIgnoreCase(loop);
    }
  }

  public record JudgeSettings(@Nullable String model, @Nullable String prompt) {}
}
