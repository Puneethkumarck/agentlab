package com.agentlab.platform.run;

import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.run.RunFixtures.OTHER_SEARCH;
import static com.agentlab.platform.run.RunFixtures.SEARCH;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunFixtures.Stopped;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class RunContextTest {

  private final AtomicLong nanos = new AtomicLong(1_000);
  private final RunId id = RunId.random();
  private final List<Stopped> stops = new CopyOnWriteArrayList<>();

  @Test
  void shouldSumStepsAndTokens() {
    // given
    var run = run(id, new RunBudget(5, 1_000, Duration.ofSeconds(10)), nanos, stops);

    run.reserveStep();
    run.afterModelCall(120, SEARCH);
    run.reserveStep();
    run.afterModelCall(130, OTHER_SEARCH);

    // when
    var usage = run.usage();

    // then
    assertThat(usage).isEqualTo(new RunUsage(2, 250, Duration.ZERO));
  }

  @Test
  void shouldSumUsageOfRecordedModelCallsByKind() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);
    run.recordCall(new ModelCall("claude-opus-5-5", new TokenUsage(3_000, 100, 0, 2_300)));
    run.recordCall(new ModelCall("claude-sonnet-5-5", new TokenUsage(500, 100, 2_300, 0)));

    // when
    var usage = run.tokenUsage();

    // then
    assertThat(usage).isEqualTo(new TokenUsage(3_500, 200, 2_300, 2_300));
    assertThat(run.calls())
        .extracting(ModelCall::model)
        .containsExactly("claude-opus-5-5", "claude-sonnet-5-5");
  }

  @Test
  void shouldStopAtStepCapBeforeTheNextCall() {
    // given
    var run = run(id, new RunBudget(1, 1_000, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.afterModelCall(120, SEARCH);

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.stopOutcome()).contains(RunOutcome.STEP_LIMIT);
  }

  @Test
  void shouldMeasureElapsedTimeFromStart() {
    // given
    var run = run(id, new RunBudget(5, 1_000, Duration.ofSeconds(1)), nanos, stops);
    run.reserveStep();
    nanos.addAndGet(Duration.ofMillis(1_500).toNanos());

    // when
    var stop = run.afterModelCall(120, SEARCH);

    // then
    assertThat(stop).contains(RunOutcome.TIMEOUT);
  }

  @Test
  void shouldStagnateAgainstPreviousStep() {
    // given
    var run = run(id, new RunBudget(5, 1_000, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.afterModelCall(120, SEARCH);
    run.reserveStep();

    // when
    var stop = run.afterModelCall(120, SEARCH);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldKeepFirstStopOutcome() {
    // given
    var run = run(id, new RunBudget(5, 100, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.afterModelCall(120, SEARCH);
    nanos.addAndGet(Duration.ofSeconds(20).toNanos());

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldHaveNoStopOutcomeWithinBudget() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).isEmpty();
    assertThat(run.stopOutcome()).isEmpty();
  }

  @Test
  void shouldStopNextCallAfterGuardTrip() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);
    run.tripGuard();

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.GUARD_TRIPPED);
  }

  @Test
  void shouldKeepBudgetStopWhenGuardTripsLater() {
    // given
    var run = run(id, new RunBudget(5, 100, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.afterModelCall(120, SEARCH);

    // when
    run.tripGuard();

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldReportStopOnceWhenFirstSet() {
    // given
    var run = run(id, new RunBudget(5, 100, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.afterModelCall(120, SEARCH);
    run.reserveStep();
    run.reserveStep();

    // when
    run.tripGuard();

    // then
    assertThat(stops)
        .containsExactly(
            new Stopped(id, RunOutcome.BUDGET_EXHAUSTED, new RunUsage(1, 120, Duration.ZERO)));
  }

  @Test
  void shouldReportGuardTrip() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);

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
    var run = run(id, RunBudget.defaults(), nanos, stops);

    // when
    var goal = run.goalTool();

    // then
    assertThat(goal).contains(GOAL);
  }

  @Test
  void shouldStopWithModelRefusedAndCountTheRefusedReply() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);
    run.reserveStep();

    // when
    var stop = run.afterRefusal(40);

    // then
    assertThat(stop).contains(RunOutcome.MODEL_REFUSED);
    assertThat(run.reserveStep()).contains(RunOutcome.MODEL_REFUSED);
    assertThat(run.usage()).isEqualTo(new RunUsage(1, 40, Duration.ZERO));
    assertThat(stops)
        .containsExactly(
            new Stopped(id, RunOutcome.MODEL_REFUSED, new RunUsage(1, 40, Duration.ZERO)));
  }

  @Test
  void shouldPreferRefusalOverBudgetStopOfTheSameReply() {
    // given
    var run = run(id, new RunBudget(1, 100, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();

    // when
    var stop = run.afterRefusal(500);

    // then
    assertThat(stop).contains(RunOutcome.MODEL_REFUSED);
  }

  @Test
  void shouldKeepGuardTripWhenRefusedLater() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);
    run.tripGuard();

    // when
    var stop = run.afterRefusal(40);

    // then
    assertThat(stop).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(stops).extracting(Stopped::outcome).containsExactly(RunOutcome.GUARD_TRIPPED);
  }

  @Test
  void shouldStartOnThePrimaryModel() {
    // when
    var run = run(id, RunBudget.defaults(), nanos, stops);

    // then
    assertThat(run.onFallbackModel()).isFalse();
  }

  @Test
  void shouldStayOnTheFallbackModelOnceSwitched() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);
    run.switchToFallbackModel();

    // when
    run.switchToFallbackModel();

    // then
    assertThat(run.onFallbackModel()).isTrue();
  }

  @Test
  void shouldKnowOnlyTheThinkingTheFallbackModelWrote() {
    // given
    var run = run(id, RunBudget.defaults(), nanos, stops);

    // when
    run.recordFallbackThinking(List.of("first", "second"));

    // then
    assertThat(List.of("first", "second")).allMatch(run::isFallbackThinking);
    assertThat(run.isFallbackThinking("of the primary")).isFalse();
  }

  @Test
  void shouldCountAStepWhenItIsReserved() {
    // given
    var run = run(id, new RunBudget(1, 1_000, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(stops)
        .containsExactly(new Stopped(id, RunOutcome.STEP_LIMIT, new RunUsage(1, 0, Duration.ZERO)));
  }

  @Test
  void shouldReserveNoMoreThanTheCapInParallel() {
    // given
    var run = run(id, new RunBudget(100, 1_000, Duration.ofSeconds(10)), nanos, stops);

    // when
    var reserved =
        IntStream.range(0, 10_000).parallel().filter(call -> run.reserveStep().isEmpty()).count();

    // then
    assertThat(reserved).isEqualTo(100);
    assertThat(run.usage().steps()).isEqualTo(100);
    assertThat(stops).hasSize(1);
  }

  @Test
  void shouldAddTokensOfAReplyThatArrivesAfterTheStop() {
    // given
    var run = run(id, new RunBudget(1, 1_000, Duration.ofSeconds(10)), nanos, stops);
    run.reserveStep();
    run.reserveStep();

    // when
    var stop = run.afterModelCall(120, Step.of());

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.usage()).isEqualTo(new RunUsage(1, 120, Duration.ZERO));
  }

  @Test
  void shouldHaveNoGoalToolAsAWorkflow() {
    // when
    var run = workflow();

    // then
    assertThat(run.goalTool()).isEmpty();
  }

  @Test
  void shouldCountAnEarlierRunsStepsAgainstTheCap() {
    // given
    var defaults = RunBudget.defaults();
    var budget = new RunBudget(3, defaults.tokenBudget(), defaults.timeout());
    var run = RunFixtures.workflow(budget, nanos, new PaidUsage(3, 0), StageOutputs.NONE);

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.ownSteps()).isZero();
  }

  @Test
  void shouldCountAnEarlierRunsTokensAgainstTheBudget() {
    // given
    var defaults = RunBudget.defaults();
    var budget = new RunBudget(5, 1_000, defaults.timeout());
    var run = RunFixtures.workflow(budget, nanos, new PaidUsage(1, 900), StageOutputs.NONE);
    run.reserveStep();

    // when
    var stop = run.afterModelCall(200, Step.of());

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldGoOnWithTheStepsAndTokensUsedBefore() {
    // given
    var budget = new RunBudget(3, 1_000, Duration.ofSeconds(10));
    var run =
        RunContext.goOn(
            id, budget, GOAL, RunStopListener.NONE, new SavedLoop(2, 250, null, false, List.of()));
    run.reserveStep();
    run.afterModelCall(100, SEARCH);

    // when
    var stop = run.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.loop()).isEqualTo(new SavedLoop(3, 350, SEARCH, false, List.of()));
    assertThat(run.ownSteps()).isEqualTo(1);
  }

  @Test
  void shouldNoticeTheSameLookupsAcrossAStop() {
    // given
    var before = new SavedLoop(1, 100, SEARCH, false, List.of());
    var run = RunContext.goOn(id, RunBudget.defaults(), GOAL, RunStopListener.NONE, before);
    run.reserveStep();

    // when
    var stop = run.afterModelCall(100, SEARCH);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldStayOnTheFallbackModelWithItsThinking() {
    // given
    var before = new SavedLoop(1, 100, SEARCH, true, List.of("its thinking"));

    // when
    var run = RunContext.goOn(id, RunBudget.defaults(), GOAL, RunStopListener.NONE, before);

    // then
    assertThat(run.onFallbackModel()).isTrue();
    assertThat(run.isFallbackThinking("its thinking")).isTrue();
    assertThat(run.loop()).isEqualTo(before);
  }
}
