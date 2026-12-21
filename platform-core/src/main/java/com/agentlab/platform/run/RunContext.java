package com.agentlab.platform.run;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;

public final class RunContext {

  public static final String KEY = "agentlab-run";

  private final RunId id;
  private final RunBudget budget;
  private final @Nullable String goalTool;
  private final LongSupplier nanoTime;
  private final RunStopListener stopListener;
  private final long startNanos;
  private final PaidUsage carried;
  private final StageOutputs outputs;
  private int steps;
  private long tokens;
  private @Nullable Step previous;
  private @Nullable RunOutcome stopOutcome;
  private @Nullable List<?> historyAtFallback;
  private final List<ModelCall> calls = new ArrayList<>();
  private List<?> recordedMessages = List.of();
  private final Map<Integer, String> notices = new HashMap<>();

  public RunContext(RunId id, RunBudget budget, String goalTool, LongSupplier nanoTime) {
    this(id, budget, goalTool, nanoTime, RunStopListener.NONE);
  }

  public RunContext(
      RunId id,
      RunBudget budget,
      String goalTool,
      LongSupplier nanoTime,
      RunStopListener stopListener) {
    this(
        id,
        budget,
        nanoTime,
        stopListener,
        Objects.requireNonNull(goalTool, "goalTool"),
        PaidUsage.NONE,
        StageOutputs.NONE);
  }

  RunContext(
      RunId id,
      RunBudget budget,
      LongSupplier nanoTime,
      RunStopListener stopListener,
      @Nullable String goalTool,
      PaidUsage carried,
      StageOutputs outputs) {
    this.id = id;
    this.budget = budget;
    this.goalTool = goalTool;
    this.nanoTime = nanoTime;
    this.stopListener = stopListener;
    this.startNanos = nanoTime.getAsLong();
    this.carried = carried;
    this.outputs = outputs;
    this.steps = carried.steps();
    this.tokens = carried.tokens();
  }

  public static RunContext start(RunId id, RunBudget budget, String goalTool) {
    return start(id, budget, goalTool, RunStopListener.NONE);
  }

  public static RunContext start(
      RunId id, RunBudget budget, String goalTool, RunStopListener stopListener) {
    return new RunContext(id, budget, goalTool, System::nanoTime, stopListener);
  }

  public static RunContext startWorkflow(RunId id, RunBudget budget, RunStopListener stopListener) {
    return startWorkflow(id, budget, stopListener, PaidUsage.NONE, StageOutputs.NONE);
  }

  public static RunContext startWorkflow(
      RunId id,
      RunBudget budget,
      RunStopListener stopListener,
      PaidUsage carried,
      StageOutputs outputs) {
    return new RunContext(id, budget, System::nanoTime, stopListener, null, carried, outputs);
  }

  public RunId id() {
    return id;
  }

  public RunBudget budget() {
    return budget;
  }

  public Optional<String> goalTool() {
    return Optional.ofNullable(goalTool);
  }

  public StageOutputs outputs() {
    return outputs;
  }

  public synchronized PaidUsage paidUsage() {
    return new PaidUsage(carried.steps() + calls.size(), tokens);
  }

  public synchronized int ownSteps() {
    return steps - carried.steps();
  }

  public synchronized Optional<RunOutcome> reserveStep() {
    if (stopOutcome == null) {
      StopRules.beforeModelCall(budget, usage()).ifPresent(this::stop);
    }
    if (stopOutcome == null) {
      steps++;
    }
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterModelCall(long stepTokens, Step step) {
    tokens += stepTokens;
    if (stopOutcome == null) {
      StopRules.afterReply(budget, usage(), step, previous, goalTool).ifPresent(this::stop);
    }
    previous = step;
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterRefusal(long stepTokens) {
    tokens += stepTokens;
    if (stopOutcome == null) {
      stop(RunOutcome.MODEL_REFUSED);
    }
    return stopOutcome();
  }

  public synchronized void recordCall(ModelCall call) {
    calls.add(call);
  }

  public synchronized int firstUnrecordedMessage(List<?> messages) {
    if (goalTool == null) {
      return 0;
    }
    var recorded = recordedMessages.size();
    var continued =
        recorded < messages.size() && sharedMessages(recordedMessages, messages) == recorded;
    recordedMessages = List.copyOf(messages);
    return continued ? recorded : 0;
  }

  public synchronized List<ModelCall> calls() {
    return List.copyOf(calls);
  }

  public synchronized TokenUsage tokenUsage() {
    return calls.stream().map(ModelCall::usage).reduce(TokenUsage.NONE, TokenUsage::plus);
  }

  public synchronized void switchToFallbackModel(List<?> history) {
    if (historyAtFallback == null) {
      historyAtFallback = List.copyOf(history);
    }
  }

  public synchronized boolean onFallbackModel() {
    return historyAtFallback != null;
  }

  public synchronized int messagesBeforeFallback(List<?> history) {
    return historyAtFallback == null ? 0 : sharedMessages(historyAtFallback, history);
  }

  private static int sharedMessages(List<?> earlier, List<?> later) {
    var shared = 0;
    while (shared < Math.min(earlier.size(), later.size())
        && earlier.get(shared).equals(later.get(shared))) {
      shared++;
    }
    return shared;
  }

  public synchronized void addNotice(int afterMessages, String notice) {
    notices.put(afterMessages, notice);
  }

  public synchronized Map<Integer, String> notices() {
    return Map.copyOf(notices);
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

  public synchronized boolean keepsLateReply() {
    return stopOutcome == RunOutcome.TIMEOUT && goalTool == null;
  }

  public synchronized Optional<RunOutcome> stopOutcome() {
    return Optional.ofNullable(stopOutcome);
  }
}
