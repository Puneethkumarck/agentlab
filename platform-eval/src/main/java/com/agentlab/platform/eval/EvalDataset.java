package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.util.List;

public record EvalDataset(
    String agent, double threshold, BigDecimal spendCapUsd, Gate gate, List<EvalCase> cases) {

  public EvalDataset {
    cases = List.copyOf(cases);
  }

  public record Gate(String model, String loop) {

    public boolean appliesTo(String model, String loop) {
      return this.model.equals(model) && this.loop.equalsIgnoreCase(loop);
    }
  }
}
