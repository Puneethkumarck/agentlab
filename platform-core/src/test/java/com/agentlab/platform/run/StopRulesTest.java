package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class StopRulesTest {

  private static final RunBudget BUDGET = new RunBudget(3, 1_000, Duration.ofSeconds(10));
  private static final String GOAL = "final_answer";
  private static final Step SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"a\"}"));
  private static final Step OTHER_SEARCH =
      Step.of(new ToolCallRequest("wiki_search", "{\"query\":\"b\"}"));
  private static final Step ANSWER = Step.of(new ToolCallRequest(GOAL, "{\"answer\":\"x\"}"));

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
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, Optional.of(SEARCH), GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldPutBudgetBeforeGoal() {
    // given
    var usage = new RunUsage(1, 1_000, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, Optional.empty(), GOAL);

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldPutTimeoutBeforeGoal() {
    // given
    var usage = new RunUsage(1, 100, Duration.ofSeconds(10));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, Optional.empty(), GOAL);

    // then
    assertThat(stop).contains(RunOutcome.TIMEOUT);
  }

  @Test
  void shouldPutGoalBeforeStagnation() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, ANSWER, Optional.of(ANSWER), GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldStagnateOnSameToolCallsTwiceInARow() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, SEARCH, Optional.of(SEARCH), GOAL);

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
    var stop = StopRules.afterReply(BUDGET, usage, Step.of(b, a), Optional.of(Step.of(a, b)), GOAL);

    // then
    assertThat(stop).contains(RunOutcome.STAGNATED);
  }

  @Test
  void shouldNotStagnateOnDifferentArguments() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, OTHER_SEARCH, Optional.of(SEARCH), GOAL);

    // then
    assertThat(stop).isEmpty();
  }

  @Test
  void shouldNeverStagnateOnStepsWithoutToolCalls() {
    // given
    var usage = new RunUsage(2, 240, Duration.ofSeconds(1));

    // when
    var stop = StopRules.afterReply(BUDGET, usage, Step.of(), Optional.of(Step.of()), GOAL);

    // then
    assertThat(stop).isEmpty();
  }
}
