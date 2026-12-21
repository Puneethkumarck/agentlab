package com.agentlab.platform.run;

import static com.agentlab.platform.run.RunFixtures.startedTogether;
import static com.agentlab.platform.run.RunFixtures.usedBy;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunFixtures.Stopped;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class ChildRunsTest {

  private static final Duration MINUTE = Duration.ofMinutes(1);
  private static final ModelCall CALL = new ModelCall("primary", new TokenUsage(80, 20, 0, 0));

  private final AtomicLong clock = new AtomicLong();
  private final List<Stopped> stops = new CopyOnWriteArrayList<>();
  private final InMemoryStageOutputs outputs = new InMemoryStageOutputs();

  @Test
  void shouldShareTheTokensLeftEquallyAmongTheChildrenNotYetStarted() {
    // given
    var parent = workflow(new RunBudget(20, 1_100, MINUTE), clock, stops, outputs);
    usedBy(parent, 100);
    clock.addAndGet(Duration.ofSeconds(20).toNanos());
    var children = parent.children(5, 2);
    children.start();

    // when
    var second = children.start().orElseThrow();

    // then
    assertThat(second.budget()).isEqualTo(new RunBudget(2, 200, Duration.ofSeconds(40)));
    assertThat(second.parentId()).contains(parent.id());
    assertThat(second.goalTool()).isEmpty();
  }

  @Test
  void shouldNeverHandOutMoreThanTheParentHasWhenChildrenStartTogether() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(8, 2);

    // when
    var started = startedTogether(children, 8);

    // then
    assertThat(started).extracting(child -> child.budget().tokenBudget()).containsOnly(125L);
  }

  @Test
  void shouldGiveTheNextChildWhatTheEarlierOneDidNotUse() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(2, 2);
    var first = children.start().orElseThrow();
    usedBy(first, 100);
    children.end(first);

    // when
    var second = children.start().orElseThrow();

    // then
    assertThat(second.budget().tokenBudget()).isEqualTo(900);
  }

  @Test
  void shouldStillHoldTheUnusedShareOfAChildThatRuns() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(2, 2);
    usedBy(children.start().orElseThrow(), 100);

    // when
    var second = children.start().orElseThrow();

    // then
    assertThat(second.budget().tokenBudget()).isEqualTo(500);
  }

  @Test
  void shouldStopOnlyTheChildWhoseReplyReachesItsShare() {
    // given
    var parent = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs);
    var child = parent.children(2, 2).start().orElseThrow();
    child.reserveStep();

    // when
    var stop = child.afterModelCall(500, Step.of());

    // then
    assertThat(stop).contains(RunOutcome.BUDGET_EXHAUSTED);
    assertThat(parent.stopOutcome()).isEmpty();
    assertThat(stops).extracting(Stopped::runId).containsExactly(child.id());
  }

  @Test
  void shouldStartNoChildWhenTheTokensAreUsed() {
    // given
    var parent = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs);
    var children = parent.children(2, 2);
    usedBy(parent, 1_000);

    // when
    var child = children.start();

    // then
    assertThat(child).isEmpty();
    assertThat(parent.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldStartNoChildWhenItsShareWouldBeEmpty() {
    // given
    var parent = workflow(new RunBudget(20, 3, MINUTE), clock, stops, outputs);
    var children = parent.children(5, 2);

    // when
    var child = children.start();

    // then
    assertThat(child).isEmpty();
    assertThat(parent.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
  }

  @Test
  void shouldKeepTheStepCapOfTheParentOverAllChildren() {
    // given
    var parent = workflow(new RunBudget(1, 1_000, MINUTE), clock, stops, outputs);
    var children = parent.children(2, 2);
    var first = children.start().orElseThrow();
    var second = children.start().orElseThrow();
    first.reserveStep();

    // when
    var stop = second.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.STEP_LIMIT);
    assertThat(parent.usage().steps()).isEqualTo(1);
  }

  @Test
  void shouldRefuseAChildItsNextCallOnceTheParentEndedWithAnothersOutcome() {
    // given
    var parent = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs);
    var children = parent.children(2, 2);
    var refused = children.start().orElseThrow();
    var other = children.start().orElseThrow();
    refused.afterRefusal(10);
    parent.stopWith(RunOutcome.MODEL_REFUSED);

    // when
    var stop = other.reserveStep();

    // then
    assertThat(stop).contains(RunOutcome.MODEL_REFUSED);
    assertThat(parent.usage().steps()).isZero();
    assertThat(stops)
        .extracting(Stopped::runId)
        .containsExactly(refused.id(), parent.id(), other.id());
  }

  @Test
  void shouldCountWhatItsChildrenUsed() {
    // given
    var parent = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs);
    var children = parent.children(2, 2);
    var first = children.start().orElseThrow();
    var second = children.start().orElseThrow();
    first.recordCall(CALL);
    usedBy(first, 100);
    second.recordCall(CALL);

    // when
    usedBy(second, 100);

    // then
    assertThat(parent.usage()).isEqualTo(new RunUsage(2, 200, Duration.ZERO));
    assertThat(parent.calls()).containsExactly(CALL, CALL);
    assertThat(first.calls()).containsExactly(CALL);
    assertThat(first.paidUsage()).isEqualTo(new PaidUsage(2, 200));
    assertThat(first.outputs()).isSameAs(outputs);
  }

  @Test
  void shouldMoveTheWholeRunToTheFallbackModel() {
    // given
    var parent = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs);
    var children = parent.children(2, 2);
    var first = children.start().orElseThrow();
    var second = children.start().orElseThrow();

    // when
    first.switchToFallbackModel(List.of("system", "first"));

    // then
    assertThat(List.of(parent, first, second)).allMatch(RunContext::onFallbackModel);
  }

  @Test
  void shouldTellApartTheMessagesEachChildHadBeforeItsOwnFirstFallbackCall() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(2, 2);
    var first = children.start().orElseThrow();
    var second = children.start().orElseThrow();
    first.switchToFallbackModel(List.of("system", "first"));

    // when
    second.switchToFallbackModel(List.of("system", "second", "primary reply", "repair"));

    // then
    assertThat(first.messagesBeforeFallback(List.of("system", "first", "fallback reply")))
        .isEqualTo(2);
    assertThat(
            second.messagesBeforeFallback(List.of("system", "second", "primary reply", "repair")))
        .isEqualTo(4);
  }

  @Test
  void shouldRefuseChildrenOfAChild() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(1, 2);
    var child = children.start().orElseThrow();

    // when/then
    assertThatThrownBy(() -> child.children(1, 1))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("A child run has no children");
  }

  @Test
  void shouldStartNoMoreChildrenThanAskedFor() {
    // given
    var children = workflow(new RunBudget(20, 1_000, MINUTE), clock, stops, outputs).children(1, 2);
    children.start();

    // when/then
    assertThatThrownBy(children::start)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("All child runs have started");
  }
}
