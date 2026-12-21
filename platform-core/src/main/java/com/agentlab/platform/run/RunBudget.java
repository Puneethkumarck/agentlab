package com.agentlab.platform.run;

import java.time.Duration;

public record RunBudget(int maxSteps, long tokenBudget, Duration timeout) {

  public static final int DEFAULT_MAX_STEPS = 10;
  public static final long DEFAULT_TOKEN_BUDGET = 60_000;
  public static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(2);

  private static final int LOOK_UP_ANSWER_AND_REPAIR = 3;
  private static final double GROWTH = 2;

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

  public RunBudget plusSteps(int steps) {
    return new RunBudget(maxSteps + steps, tokenBudget, timeout);
  }

  public boolean nearlyUsed(RunUsage usage) {
    return usage.steps() > 0 && stepsThatFit(usage) < LOOK_UP_ANSWER_AND_REPAIR + 1;
  }

  public boolean fitsALookUp(RunUsage usage) {
    return stepsThatFit(usage) >= LOOK_UP_ANSWER_AND_REPAIR;
  }

  public boolean fitsOneMoreStepOnly(RunUsage usage) {
    return usage.steps() > 0 && stepsThatFit(usage) < 2;
  }

  private double stepsThatFit(RunUsage usage) {
    var byTokens =
        stepsThatFit(tokenBudget, usage.tokens(), GROWTH * usage.tokens() / usage.steps());
    var byTime =
        stepsThatFit(
            timeout.toNanos(),
            usage.elapsed().toNanos(),
            (double) usage.elapsed().toNanos() / usage.steps());
    return Math.min(maxSteps - usage.steps(), Math.min(byTokens, byTime));
  }

  private static double stepsThatFit(long limit, long used, double nextStep) {
    return nextStep > 0 ? (limit - used) / nextStep : Double.MAX_VALUE;
  }
}
