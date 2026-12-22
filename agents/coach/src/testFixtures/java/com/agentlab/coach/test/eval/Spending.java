package com.agentlab.coach.test.eval;

import java.math.BigDecimal;

public final class Spending {

  private final BigDecimal cap;
  private BigDecimal spent;

  public Spending(BigDecimal cap, BigDecimal spent) {
    this.cap = cap;
    this.spent = spent;
  }

  void add(BigDecimal cost) {
    spent = spent.add(cost);
  }

  void requireRoom() {
    if (spent.compareTo(cap) > 0) {
      throw new IllegalStateException(
          "The run has cost %s USD, more than its cap of %s"
              .formatted(spent.toPlainString(), cap.toPlainString()));
    }
  }
}
