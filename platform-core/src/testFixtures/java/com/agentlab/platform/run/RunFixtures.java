package com.agentlab.platform.run;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.audit.AuditLog;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class RunFixtures {

  public static final String GOAL = "final_answer";
  public static final Step SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"a\"}"));
  public static final Step OTHER_SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"b\"}"));
  public static final Step ANSWER = Step.of(new ToolCallRequest(GOAL, "{\"answer\":\"x\"}"));

  public static RunContext run() {
    return RunContext.start(RunId.random(), RunBudget.defaults(), GOAL);
  }

  public static RunContext workflow() {
    return workflow(RunBudget.defaults());
  }

  public static RunContext workflow(RunBudget budget) {
    return RunContext.startWorkflow(RunId.random(), budget, RunStopListener.NONE);
  }

  public static RunContext workflow(
      RunBudget budget, AtomicLong clock, PaidUsage carried, StageOutputs outputs) {
    return new RunContext(
        RunId.random(), budget, clock::get, RunStopListener.NONE, null, carried, outputs);
  }

  public static RunContext workflow(
      RunBudget budget, AtomicLong clock, List<Stopped> stops, StageOutputs outputs) {
    return new RunContext(
        RunId.random(),
        budget,
        clock::get,
        (runId, outcome, usage) -> stops.add(new Stopped(runId, outcome, usage)),
        null,
        PaidUsage.NONE,
        outputs);
  }

  public static void usedBy(RunContext run, long tokens) {
    run.reserveStep();
    run.afterModelCall(tokens, Step.of());
  }

  public static List<RunContext> startedTogether(ChildRuns children, int count) {
    var started =
        IntStream.range(0, count)
            .mapToObj(child -> CompletableFuture.supplyAsync(() -> children.start().orElseThrow()))
            .toList();
    return started.stream().map(CompletableFuture::join).toList();
  }

  public static RunContext run(RunBudget budget, AtomicLong clock) {
    return new RunContext(RunId.random(), budget, GOAL, clock::get);
  }

  public static RunContext run(RunId id, RunBudget budget, AtomicLong clock, List<Stopped> stops) {
    return new RunContext(
        id,
        budget,
        GOAL,
        clock::get,
        (runId, outcome, usage) -> stops.add(new Stopped(runId, outcome, usage)));
  }

  public record Stopped(RunId runId, RunOutcome outcome, RunUsage usage) {}

  public static RunContext runWithTwoCalls(RunId id, String model, AtomicLong clock) {
    var run = run(id, clock);
    run.reserveStep();
    run.afterModelCall(5_400, Step.of());
    run.recordCall(new ModelCall(model, new TokenUsage(3_000, 100, 0, 2_300)));
    run.reserveStep();
    run.afterModelCall(2_900, Step.of());
    run.recordCall(new ModelCall(model, new TokenUsage(500, 100, 2_300, 0)));
    return run;
  }

  public static RunContext run(AuditLog audit) {
    return RunContext.start(RunId.random(), RunBudget.defaults(), GOAL, audit);
  }

  public static RunContext run(RunId id, AtomicLong clock) {
    return new RunContext(id, RunBudget.defaults(), GOAL, clock::get);
  }
}
