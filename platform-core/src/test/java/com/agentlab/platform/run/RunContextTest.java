package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RunContextTest {

  private static final String GOAL = "final_answer";
  private static final Step SEARCH = Step.of(new ToolCallRequest("wiki_search", "{\"q\":\"a\"}"));
  private static final Step OTHER = Step.of(new ToolCallRequest("wiki_search", "{\"q\":\"b\"}"));

  private final AtomicLong nanos = new AtomicLong(1_000);
  private final RunId id = RunId.random();

  private RunContext run(RunBudget budget) {
    return new RunContext(id, budget, GOAL, nanos::get);
  }

  @Test
  void shouldSumStepsAndTokens() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(10)));

    // when
    run.beforeModelCall();
    run.afterModelCall(120, SEARCH);
    run.beforeModelCall();
    run.afterModelCall(130, OTHER);

    // then
    assertThat(run.usage()).isEqualTo(new RunUsage(2, 250, Duration.ZERO));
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
}
