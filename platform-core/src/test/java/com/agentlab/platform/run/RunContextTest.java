package com.agentlab.platform.run;

import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.run.RunFixtures.OTHER_SEARCH;
import static com.agentlab.platform.run.RunFixtures.SEARCH;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RunContextTest {

  private final AtomicLong nanos = new AtomicLong(1_000);
  private final RunId id = RunId.random();
  private final List<Stopped> stops = new CopyOnWriteArrayList<>();

  private RunContext run(RunBudget budget) {
    return new RunContext(
        id,
        budget,
        GOAL,
        nanos::get,
        (runId, outcome, usage) -> stops.add(new Stopped(runId, outcome, usage)));
  }

  private record Stopped(RunId runId, RunOutcome outcome, RunUsage usage) {}

  @Test
  void shouldSumStepsAndTokens() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(10)));

    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);
    run.beforeModelCall();
    run.afterModelCall(130, OTHER_SEARCH);

    // when
    var usage = run.usage();

    // then
    assertThat(usage).isEqualTo(new RunUsage(2, 250, Duration.ZERO));
  }

  @Test
  void shouldStopAtStepCapBeforeTheNextCall() {
    // given
    var run = run(new RunBudget(1, 1_000, Duration.ofSeconds(10)));
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);

    // when
    var stop = run.beforeModelCall();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.stopOutcome()).contains(RunOutcome.STEP_LIMIT);
  }

  @Test
  void shouldMeasureElapsedTimeFromStart() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(1)));
    run.beforeModelCall();
    nanos.addAndGet(Duration.ofMillis(1_500).toNanos());

    // when
    var stop = run.afterModelCall(120, SEARCH);

    // then
    assertThat(stop).contains(RunOutcome.TIMEOUT);
  }

  @Test
  void shouldStagnateAgainstPreviousStep() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(10)));
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);
    run.beforeModelCall();

    // when
    var stop = run.afterModelCall(120, SEARCH);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldKeepFirstStopOutcome() {
    // given
    var run = run(new RunBudget(5, 100, Duration.ofSeconds(10)));
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);
    nanos.addAndGet(Duration.ofSeconds(20).toNanos());

    // when
    var stop = run.beforeModelCall();

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldHaveNoStopOutcomeWithinBudget() {
    // given
    var run = run(RunBudget.defaults());

    // when
    var stop = run.beforeModelCall();

    // then
    assertThat(stop).isEmpty();
    assertThat(run.stopOutcome()).isEmpty();
  }

  @Test
  void shouldStopNextCallAfterGuardTrip() {
    // given
    var run = run(RunBudget.defaults());
    run.tripGuard();

    // when
    var stop = run.beforeModelCall();

    // then
    assertThat(stop).contains(RunOutcome.GUARD_TRIPPED);
  }

  @Test
  void shouldKeepBudgetStopWhenGuardTripsLater() {
    // given
    var run = run(new RunBudget(5, 100, Duration.ofSeconds(10)));
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);

    // when
    run.tripGuard();

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldReportStopOnceWhenFirstSet() {
    // given
    var run = run(new RunBudget(5, 100, Duration.ofSeconds(10)));
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);

    // when
    run.beforeModelCall();
    run.beforeModelCall();
    run.tripGuard();

    // then
    assertThat(stops)
        .containsExactly(
            new Stopped(id, RunOutcome.BUDGET_EXHAUSTED, new RunUsage(1, 120, Duration.ZERO)));
  }

  @Test
  void shouldReportGuardTrip() {
    // given
    var run = run(RunBudget.defaults());

    // when
    run.tripGuard();

    // then
    assertThat(stops)
        .containsExactly(
            new Stopped(id, RunOutcome.GUARD_TRIPPED, new RunUsage(0, 0, Duration.ZERO)));
  }

  @Test
  void shouldExposeGoalTool() {
    // given
    var run = run(RunBudget.defaults());

    // when
    var goal = run.goalTool();

    // then
    assertThat(goal).isEqualTo(GOAL);
  }
}
