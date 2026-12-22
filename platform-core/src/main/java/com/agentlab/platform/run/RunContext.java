package com.agentlab.platform.run;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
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
  private final @Nullable RunContext parent;
  private final Map<RunId, Long> heldByChildren = new HashMap<>();
  private int steps;
  private long tokens;
  private @Nullable Step previous;
  private @Nullable RunOutcome stopOutcome;
  private boolean switchedToFallback;
  private final Set<Object> fallbackThinking = new HashSet<>();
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
    this(id, budget, nanoTime, stopListener, goalTool, carried, outputs, null);
  }

  private RunContext(
      RunId id,
      RunBudget budget,
      LongSupplier nanoTime,
      RunStopListener stopListener,
      @Nullable String goalTool,
      PaidUsage carried,
      StageOutputs outputs,
      @Nullable RunContext parent) {
    this.id = id;
    this.budget = budget;
    this.goalTool = goalTool;
    this.nanoTime = nanoTime;
    this.stopListener = stopListener;
    this.startNanos = nanoTime.getAsLong();
    this.carried = carried;
    this.outputs = outputs;
    this.parent = parent;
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

  public static RunContext goOn(
      RunId id, RunBudget budget, String goalTool, RunStopListener stopListener, SavedLoop saved) {
    var run =
        new RunContext(
            id,
            budget,
            System::nanoTime,
            stopListener,
            Objects.requireNonNull(goalTool, "goalTool"),
            new PaidUsage(saved.steps(), saved.tokens()),
            StageOutputs.NONE);
    run.previous = saved.lastStep();
    run.switchedToFallback = saved.onFallbackModel();
    run.fallbackThinking.addAll(saved.fallbackThinking());
    return run;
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

  public Optional<RunId> parentId() {
    return Optional.ofNullable(parent).map(RunContext::id);
  }

  public ChildRuns children(int count, int maxSteps) {
    if (parent != null) {
      throw new IllegalStateException("A child run has no children");
    }
    return new ChildRuns(this, count, maxSteps);
  }

  synchronized Optional<RunContext> startChild(int maxSteps, int notStarted) {
    var usage = usage();
    if (stopOutcome == null) {
      StopRules.beforeModelCall(budget, usage).ifPresent(this::stop);
    }
    var held = heldByChildren.values().stream().mapToLong(Long::longValue).sum();
    var share = (budget.tokenBudget() - tokens - held) / notStarted;
    if (stopOutcome == null && share < 1) {
      stop(RunOutcome.BUDGET_EXHAUSTED);
    }
    if (stopOutcome != null) {
      return Optional.empty();
    }
    var childBudget = new RunBudget(maxSteps, share, budget.timeout().minus(usage.elapsed()));
    var child =
        new RunContext(
            RunId.random(),
            childBudget,
            nanoTime,
            stopListener,
            null,
            PaidUsage.NONE,
            outputs,
            this);
    heldByChildren.put(child.id, share);
    return Optional.of(child);
  }

  synchronized void endChild(RunContext child) {
    heldByChildren.remove(child.id);
  }

  private synchronized void usedByChild(RunId child, long used) {
    tokens += used;
    heldByChildren.computeIfPresent(child, (running, held) -> Math.max(held - used, 0));
  }

  private void use(long stepTokens) {
    tokens += stepTokens;
    if (parent != null) {
      parent.usedByChild(id, stepTokens);
    }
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
    return parent == null
        ? new PaidUsage(carried.steps() + calls.size(), tokens)
        : parent.paidUsage();
  }

  public synchronized SavedLoop loop() {
    return new SavedLoop(
        steps, tokens, previous, switchedToFallback, List.copyOf(fallbackThinking));
  }

  public synchronized int ownSteps() {
    return steps - carried.steps();
  }

  public synchronized Optional<RunOutcome> reserveStep() {
    if (stopOutcome == null) {
      StopRules.beforeModelCall(budget, usage()).ifPresent(this::stop);
    }
    if (stopOutcome == null && parent != null) {
      parent.reserveStep().ifPresent(this::stop);
    }
    if (stopOutcome == null) {
      steps++;
    }
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterModelCall(long stepTokens, Step step) {
    use(stepTokens);
    if (stopOutcome == null) {
      StopRules.afterReply(budget, usage(), step, previous, goalTool).ifPresent(this::stop);
    }
    previous = step;
    return stopOutcome();
  }

  public synchronized Optional<RunOutcome> afterRefusal(long stepTokens) {
    use(stepTokens);
    stopWith(RunOutcome.MODEL_REFUSED);
    return stopOutcome();
  }

  public synchronized void recordCall(ModelCall call) {
    calls.add(call);
    if (parent != null) {
      parent.recordCall(call);
    }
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

  public synchronized void switchToFallbackModel() {
    if (parent == null) {
      switchedToFallback = true;
    } else {
      parent.switchToFallbackModel();
    }
  }

  public synchronized boolean onFallbackModel() {
    return parent == null ? switchedToFallback : parent.onFallbackModel();
  }

  public synchronized void recordFallbackThinking(List<?> thinking) {
    fallbackThinking.addAll(thinking);
  }

  public synchronized boolean isFallbackThinking(Object thinking) {
    return fallbackThinking.contains(thinking);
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
    stopWith(RunOutcome.GUARD_TRIPPED);
  }

  public synchronized void stopWith(RunOutcome outcome) {
    if (stopOutcome == null) {
      stop(outcome);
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
