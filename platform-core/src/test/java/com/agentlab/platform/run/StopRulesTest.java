package com.agentlab.platform.run;

import static com.agentlab.platform.run.RunFixtures.ANSWER;
import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.run.RunFixtures.OTHER_SEARCH;
import static com.agentlab.platform.run.RunFixtures.SEARCH;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class StopRulesTest {

  private static final RunBudget BUDGET = new RunBudget(3, 1_000, Duration.ofSeconds(10));

  @Test
  void shouldRefuseCallBeyondStepCap() {
    // given
    var usage = new RunUsage(3, 2_000, Duration.ofSeconds(20));

    // when
    var stop = StopRules.beforeModelCall(BUDGET, usage);

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
  }

  @Test
  void shouldRefuseCallWhenTokensReachBudget() {
    // given
    var usage = new RunUsage(2, 1_000, Duration.ofSeconds(20));

    // when
    var stop = StopRules.beforeModelCall(BUDGET, usage);

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldRefuseCallWhenTimeIsUp() {
    // given
    var usage = new RunUsage(2, 999, Duration.ofSeconds(10));

    // when
    var stop = StopRules.beforeModelCall(BUDGET, usage);

    // then
    assertThat(stop).contains(RunOutcome.TIMEOUT);
  }

  @Test
  void shouldAllowCallWithinBudget() {
    // given
    var usage = new RunUsage(2, 999, Duration.ofSeconds(9));

    // when
    var stop = StopRules.beforeModelCall(BUDGET, usage);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldNotStopAnswerOnLastStep() {
    // given
    var usage = new RunUsage(3, 360, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, SEARCH, GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldPutBudgetBeforeGoal() {
    // given
    var usage = new RunUsage(1, 1_000, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, null, GOAL);

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldPutTimeoutBeforeGoal() {
    // given
    var usage = new RunUsage(1, 100, Duration.ofSeconds(10));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, null, GOAL);

    // then
    assertThat(stop).contains(RunOutcome.TIMEOUT);
  }

  @Test
  void shouldPutGoalBeforeStagnation() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, ANSWER, GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldStagnateOnSameToolCallsTwiceInARow() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, SEARCH, SEARCH, GOAL);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldStagnateOnSameSetInAnotherOrder() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));
    var a = new ToolCallRequest("a", "1");
    var b = new ToolCallRequest("b", "2");

    // when
    var stop = StopRules.afterReply(BUDGET, usage, Step.of(b, a), Step.of(a, b), GOAL);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldNotStagnateOnDifferentArguments() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, OTHER_SEARCH, SEARCH, GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldNeverStagnateOnStepsWithoutToolCalls() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, Step.of(), Step.of(), GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldApplyOnlyTheBudgetToAWorkflowReply() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, SEARCH, SEARCH, null);

    // then
    assertThat(stop).isEmpty();
  }
}
