package com.agentlab.platform.run;

import java.time.Duration;

public record RunBudget(int maxSteps, long tokenBudget, Duration timeout) {

  public static final int DEFAULT_MAX_STEPS = 10;
  public static final long DEFAULT_TOKEN_BUDGET = 60_000;
  public static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(2);

  private static final int LAST_STEPS = 3;
  private static final double NEARLY = 0.75;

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

  public boolean nearlyUsed(RunUsage usage) {
    return usage.steps() > 0
        && (maxSteps - usage.steps() <= LAST_STEPS
            || usage.tokens() >= tokenBudget * NEARLY
            || usage.elapsed().toNanos() >= timeout.toNanos() * NEARLY);
  }
}
