package com.agentlab.platform.run;

import java.time.Duration;

/** The limits one run must stay within (AG-L1). */
public record RunBudget(int maxSteps, long tokenBudget, Duration timeout) {

  public static final int DEFAULT_MAX_STEPS = 10;
  public static final long DEFAULT_TOKEN_BUDGET = 60_000;
  public static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(2);

  public RunBudget {
    if (maxSteps < 1) {
      throw new IllegalArgumentException("maxSteps must be positive: " + maxSteps);
    }
    if (tokenBudget < 1) {
      throw new IllegalArgumentException("tokenBudget must be positive: " + tokenBudget);
    }
    if (timeout.isNegative() || timeout.isZero()) {
      throw new IllegalArgumentException("timeout must be positive: " + timeout);
    }
  }

  public static RunBudget defaults() {
    return new RunBudget(DEFAULT_MAX_STEPS, DEFAULT_TOKEN_BUDGET, DEFAULT_TIMEOUT);
  }
}
