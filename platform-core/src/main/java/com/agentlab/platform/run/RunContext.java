package com.agentlab.platform.run;

import java.time.Duration;
import java.util.Optional;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;

/**
 * The typed state of one run (AG-L4): its ID, budget, goal tool, the steps and tokens it has used,
 * its start time, the previous step's tool calls and, once stopped, its stop outcome. Loops and
 * advisors call {@link #beforeModelCall()} and {@link #afterModelCall(long, Step)} around every
 * model call; the first stop outcome is kept.
 */
public final class RunContext {

  /** The key under which a run context travels in a model request's tool context. */
  public static final String KEY = "agentlab-run";

  private final RunId id;
  private final RunBudget budget;
  private final String goalTool;
  private final LongSupplier nanoTime;
  private final long startNanos;
  private int steps;
  private long tokens;
  private @Nullable Step previous;
  private @Nullable RunOutcome stopOutcome;

  public RunContext(RunId id, RunBudget budget, String goalTool, LongSupplier nanoTime) {
    this.id = id;
    this.budget = budget;
    this.goalTool = goalTool;
    this.nanoTime = nanoTime;
    this.startNanos = nanoTime.getAsLong();
  }

  public static RunContext start(RunId id, RunBudget budget, String goalTool) {
    return new RunContext(id, budget, goalTool, System::nanoTime);
  }

  public RunId id() {
    return id;
  }

  public RunBudget budget() {
    return budget;
  }

  public synchronized Optional<RunOutcome> beforeModelCall() {
    if (stopOutcome == null) {
      stopOutcome = StopRules.beforeModelCall(budget, usage()).orElse(null);
    }
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterModelCall(long stepTokens, Step step) {
    steps++;
    tokens += stepTokens;
    if (stopOutcome == null) {
      stopOutcome =
          StopRules.afterReply(budget, usage(), step, Optional.ofNullable(previous), goalTool)
              .orElse(null);
    }
    previous = step;
    return stopOutcome();
  }

  public synchronized RunUsage usage() {
    return new RunUsage(steps, tokens, Duration.ofNanos(nanoTime.getAsLong() - startNanos));
  }

  public synchronized Optional<RunOutcome> stopOutcome() {
    return Optional.ofNullable(stopOutcome);
  }
}
