package com.agentlab.platform.eval;

import java.math.BigDecimal;

public final class SpendCapExceededException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private SpendCapExceededException(String message) {
    super(message);
  }

  static SpendCapExceededException of(EvalDataset dataset, BigDecimal spent, int casesRun) {
    return new SpendCapExceededException(
        "Eval run for %s stopped at its spend cap of %s USD: %s USD spent after %d of %d cases"
            .formatted(
                dataset.agent(),
                dataset.spendCapUsd().toPlainString(),
                spent.toPlainString(),
                casesRun,
                dataset.cases().size()));
  }
}
