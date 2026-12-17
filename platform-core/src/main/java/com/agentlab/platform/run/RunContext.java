package com.agentlab.platform.run;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;

public final class RunContext {

  public static final String KEY = "agentlab-run";

  private final RunId id;
  private final RunBudget budget;
  private final String goalTool;
  private final LongSupplier nanoTime;
  private final RunStopListener stopListener;
  private final long startNanos;
  private int steps;
  private long tokens;
  private @Nullable Step previous;
  private @Nullable RunOutcome stopOutcome;
  private int messagesBeforeFallback = -1;
  private final List<ModelCall> calls = new ArrayList<>();
  private int recordedMessages;

  public RunContext(RunId id, RunBudget budget, String goalTool, LongSupplier nanoTime) {
    this(id, budget, goalTool, nanoTime, RunStopListener.NONE);
  }

  public RunContext(
      RunId id,
      RunBudget budget,
      String goalTool,
      LongSupplier nanoTime,
      RunStopListener stopListener) {
    this.id = id;
    this.budget = budget;
    this.goalTool = goalTool;
    this.nanoTime = nanoTime;
    this.stopListener = stopListener;
    this.startNanos = nanoTime.getAsLong();
  }

  public static RunContext start(RunId id, RunBudget budget, String goalTool) {
    return start(id, budget, goalTool, RunStopListener.NONE);
  }

  public static RunContext start(
      RunId id, RunBudget budget, String goalTool, RunStopListener stopListener) {
    return new RunContext(id, budget, goalTool, System::nanoTime, stopListener);
  }

  public RunId id() {
    return id;
  }

  public RunBudget budget() {
    return budget;
  }

  public String goalTool() {
    return goalTool;
  }

  public synchronized Optional<RunOutcome> beforeModelCall() {
    if (stopOutcome == null) {
      StopRules.beforeModelCall(budget, usage()).ifPresent(this::stop);
    }
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterModelCall(long stepTokens, Step step) {
    steps++;
    tokens += stepTokens;
    if (stopOutcome == null) {
      StopRules.afterReply(budget, usage(), step, previous, goalTool).ifPresent(this::stop);
    }
    previous = step;
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterRefusal(long stepTokens) {
    steps++;
    tokens += stepTokens;
    if (stopOutcome == null) {
      stop(RunOutcome.MODEL_REFUSED);
    }
    return stopOutcome();
  }

  public synchronized void recordCall(ModelCall call) {
    calls.add(call);
  }

  public synchronized int firstUnrecordedMessage(int messages) {
    var first = recordedMessages <= messages ? recordedMessages : 0;
    recordedMessages = messages;
    return first;
  }

  public synchronized List<ModelCall> calls() {
    return List.copyOf(calls);
  }

  public synchronized TokenUsage tokenUsage() {
    return calls.stream().map(ModelCall::usage).reduce(TokenUsage.NONE, TokenUsage::plus);
  }

  public synchronized void switchToFallbackModel(int messagesAtSwitch) {
    if (messagesBeforeFallback < 0) {
      messagesBeforeFallback = messagesAtSwitch;
    }
  }

  public synchronized boolean onFallbackModel() {
    return messagesBeforeFallback >= 0;
  }

  public synchronized int messagesBeforeFallback() {
    return messagesBeforeFallback;
  }

  public synchronized void tripGuard() {
    if (stopOutcome == null) {
      stop(RunOutcome.GUARD_TRIPPED);
    }
  }

  private void stop(RunOutcome outcome) {
    stopOutcome = outcome;
    stopListener.stopped(id, outcome, usage());
  }

  public synchronized RunUsage usage() {
    return new RunUsage(steps, tokens, Duration.ofNanos(nanoTime.getAsLong() - startNanos));
  }

  public synchronized Optional<RunOutcome> stopOutcome() {
    return Optional.ofNullable(stopOutcome);
  }
}
