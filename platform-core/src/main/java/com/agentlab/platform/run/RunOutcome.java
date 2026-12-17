package com.agentlab.platform.run;

public enum RunOutcome {
  ANSWERED,
  NOT_FOUND,
  INVALID_ANSWER,
  STEP_LIMIT,
  BUDGET_EXHAUSTED,
  TIMEOUT,
  STAGNATED,
  GUARD_TRIPPED,
  MODEL_REFUSED
}
