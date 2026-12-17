package com.agentlab.platform.run;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Optional;

/**
 * The stop rules, in AG-L3's order: step cap, budget (tokens, then wall clock), goal met,
 * stagnation. Before a model call the step cap and budget decide whether the call may be made;
 * after the reply the budget, goal met and stagnation decide whether the run goes on.
 */
@NoArgsConstructor(access = PRIVATE)
public final class StopRules {

  public static Optional<RunOutcome> beforeModelCall(RunBudget budget, RunUsage usage) {
    if (usage.steps() >= budget.maxSteps()) {
      return Optional.of(RunOutcome.STEP_LIMIT);
    }
    return overBudget(budget, usage);
  }

  public static Optional<RunOutcome> afterReply(
      RunBudget budget, RunUsage usage, Step step, Optional<Step> previous, String goalTool) {
    var overBudget = overBudget(budget, usage);
    if (overBudget.isPresent() || step.calls(goalTool)) {
      return overBudget;
    }
    var stagnated = !step.toolCalls().isEmpty() && previous.map(step::equals).orElse(false);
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
