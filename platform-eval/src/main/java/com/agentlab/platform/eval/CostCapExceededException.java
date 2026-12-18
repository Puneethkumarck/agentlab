package com.agentlab.platform.eval;

import java.math.BigDecimal;

public final class CostCapExceededException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private CostCapExceededException(String message) {
    super(message);
  }

  static CostCapExceededException of(EvalDataset dataset, BigDecimal spent, int casesRun) {
    return new CostCapExceededException(
        "Eval run for %s stopped at its cost cap of %s USD: %s USD spent after %d of %d cases"
            .formatted(
                dataset.agent(),
                dataset.costCapUsd().toPlainString(),
                spent.toPlainString(),
                casesRun,
                dataset.cases().size()));
  }
}
