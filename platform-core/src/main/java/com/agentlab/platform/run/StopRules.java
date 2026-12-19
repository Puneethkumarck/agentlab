package com.agentlab.platform.run;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class StopRules {

  public static Optional<RunOutcome> beforeModelCall(RunBudget budget, RunUsage usage) {
    if (usage.steps() >= budget.maxSteps()) {
      return Optional.of(RunOutcome.STEP_LIMIT);
    }
    return overBudget(budget, usage);
  }

  public static Optional<RunOutcome> afterReply(
      RunBudget budget,
      RunUsage usage,
      Step step,
      @Nullable Step previous,
      @Nullable String goalTool) {
    var overBudget = overBudget(budget, usage);
    if (overBudget.isPresent() || goalTool == null || step.calls(goalTool)) {
      return overBudget;
    }
    var stagnated = !step.toolCalls().isEmpty() && step.equals(previous);
    return stagnated ? Optional.of(RunOutcome.STAGNATED) : Optional.empty();
  }

  private static Optional<RunOutcome> overBudget(RunBudget budget, RunUsage usage) {
    if (usage.tokens() >= budget.tokenBudget()) {
      return Optional.of(RunOutcome.BUDGET_EXHAUSTED);
    }
    if (usage.elapsed().compareTo(budget.timeout()) >= 0) {
      return Optional.of(RunOutcome.TIMEOUT);
    }
    return Optional.empty();
  }
}
