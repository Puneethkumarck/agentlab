package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.judging;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.FALLBACK;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.MAX_WAIT;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.measuring;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.onFallbackOnly;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.onPrimary;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.rerunAfter;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.switched;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;
import com.agentlab.platform.eval.JudgeVerdict.Result;
import com.agentlab.platform.eval.test.fixtures.RerunFixtures.RecordingPrimary;
import com.agentlab.platform.eval.test.fixtures.RerunFixtures.ScriptedTarget;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class FallbackRerunTest {

  private static final EvalDataset DATASET =
      new EvalDataset(
          "newsdesk",
          0.8,
          new BigDecimal("0.10"),
          new EvalDataset.Gate("m", "chain"),
          List.of(answered("day")));
  private static final List<Grader> GRADERS = List.of(measuring("precision", 1));

  @Test
  void shouldRerunASwitchedCaseOnceThePrimaryIsBack() {
    // given
    var primary = RecordingPrimary.closed();
    var target = new ScriptedTarget(switched("0.03"), onPrimary("0.02"));

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(primary)).run(DATASET, target, "m", "chain");

    // then
    assertThat(report.results().getFirst())
        .usingRecursiveComparison()
        .ignoringFields("run.latency")
        .isEqualTo(
            new CaseResult(
                answered("day"),
                onPrimary("0.02"),
                List.of(),
                null,
                Map.of("precision", 1.0),
                new ModelSwitch(Status.RERUN, new BigDecimal("0.03"))));
    assertThat(primary.waits()).containsExactly(MAX_WAIT);
  }

  @Test
  void shouldReportASecondSwitchAndNotRunAThirdTime() {
    // given
    var target = new ScriptedTarget(switched("0.03"), switched("0.02"), onPrimary("0.01"));

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.closed()))
            .run(DATASET, target, "m", "chain");

    // then
    assertThat(report.results().getFirst().modelSwitch())
        .isEqualTo(new ModelSwitch(Status.SWITCHED_AGAIN, new BigDecimal("0.03")));
    assertThat(target.calls()).isEqualTo(2);
  }

  @Test
  void shouldKeepTheFirstRunWhenTheCircuitStaysOpen() {
    // given
    var target = new ScriptedTarget(switched("0.03"), onPrimary("0.02"));

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.stayingOpen()))
            .run(DATASET, target, "m", "chain");

    // then
    assertThat(report.results().getFirst())
        .usingRecursiveComparison()
        .ignoringFields("run.latency")
        .isEqualTo(
            new CaseResult(
                answered("day"),
                switched("0.03"),
                List.of(),
                null,
                Map.of("precision", 1.0),
                new ModelSwitch(Status.NOT_RERUN, BigDecimal.ZERO)));
    assertThat(target.calls()).isEqualTo(1);
  }

  @Test
  void shouldRerunACaseThatRanOnlyOnTheFallback() {
    // given
    var target = new ScriptedTarget(onFallbackOnly("0.03"), onPrimary("0.02"));

    // when
    new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.closed()))
        .run(DATASET, target, "m", "chain");

    // then
    assertThat(target.calls()).isEqualTo(2);
  }

  @Test
  void shouldNotWaitOrRerunWhenNoModelSwitched() {
    // given
    var primary = RecordingPrimary.closed();

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(primary))
            .run(DATASET, new ScriptedTarget(onPrimary("0.02")), "m", "chain");

    // then
    assertThat(report.results().getFirst().modelSwitch()).isNull();
    assertThat(primary.waits()).isEmpty();
  }

  @Test
  void shouldNotRerunUnlessAsked() {
    // given
    var target = new ScriptedTarget(switched("0.03"), onPrimary("0.02"));

    // when
    var report = new EvalRunner().run(DATASET, target, "m", "chain");

    // then
    assertThat(report.results().getFirst().modelSwitch()).isNull();
    assertThat(target.calls()).isEqualTo(1);
  }

  @Test
  void shouldCountTheDroppedRunTowardTheCostCap() {
    // given
    var runner = new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.closed()));
    var target = new ScriptedTarget(switched("0.06"), onPrimary("0.05"));

    // when/then
    assertThatThrownBy(() -> runner.run(DATASET, target, "m", "chain"))
        .isInstanceOf(CostCapExceededException.class)
        .hasMessage(
            "Eval run for newsdesk stopped at its cost cap of 0.10 USD: 0.11 USD spent after 1"
                + " of 1 cases");
  }

  @Test
  void shouldStopWithoutWaitingWhenTheFirstRunCrossesTheCap() {
    // given
    var primary = RecordingPrimary.closed();
    var runner = new EvalRunner(GRADERS, null, rerunAfter(primary));
    var target = new ScriptedTarget(switched("0.12"), onPrimary("0.01"));

    // when/then
    assertThatThrownBy(() -> runner.run(DATASET, target, "m", "chain"))
        .isInstanceOf(CostCapExceededException.class)
        .hasMessage(
            "Eval run for newsdesk stopped at its cost cap of 0.10 USD: 0.12 USD spent after 1"
                + " of 1 cases");
    assertThat(primary.waits()).isEmpty();
    assertThat(target.calls()).isEqualTo(1);
  }

  @Test
  void shouldNotRerunWhenEarlierCasesLeaveTooLittleUnderTheCap() {
    // given
    var dataset =
        new EvalDataset(
            "newsdesk",
            0.8,
            new BigDecimal("0.10"),
            new EvalDataset.Gate("m", "chain"),
            List.of(answered("day-1"), answered("day-2")));
    var primary = RecordingPrimary.closed();
    var runner = new EvalRunner(GRADERS, null, rerunAfter(primary));
    var target = new ScriptedTarget(onPrimary("0.06"), switched("0.06"), onPrimary("0.01"));

    // when/then
    assertThatThrownBy(() -> runner.run(dataset, target, "m", "chain"))
        .isInstanceOf(CostCapExceededException.class)
        .hasMessage(
            "Eval run for newsdesk stopped at its cost cap of 0.10 USD: 0.12 USD spent after 2"
                + " of 2 cases");
    assertThat(primary.waits()).isEmpty();
    assertThat(target.calls()).isEqualTo(2);
  }

  @Test
  void shouldLeaveTheDroppedRunOutOfTheMeanCost() {
    // given
    var target = new ScriptedTarget(switched("0.06"), onPrimary("0.02"));

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.closed()))
            .run(DATASET, target, "m", "chain");

    // then
    assertThat(report.meanCost()).isEqualByComparingTo("0.02");
  }

  @Test
  void shouldJudgeAndHandOnOnlyTheRerun() {
    // given
    var judge = judging(Result.PASS, "0.01");
    var ended = new ArrayList<CaseResult>();
    var target = new ScriptedTarget(switched("0.03"), onPrimary("0.02"));

    // when
    var report =
        new EvalRunner(GRADERS, judge, rerunAfter(RecordingPrimary.closed()))
            .run(DATASET, target, "m", "chain", ended::add);

    // then
    assertThat(judge.inputs()).extracting(JudgeInput::answer).containsExactly("on the primary");
    assertThat(ended).isEqualTo(report.results());
  }

  @Test
  void shouldLeaveTheWaitOutOfTheRerunsLatency() {
    // given
    var wait = Duration.ofMillis(300);
    var target = new ScriptedTarget(switched("0.03"), onPrimary("0.02"));

    // when
    var report =
        new EvalRunner(GRADERS, null, rerunAfter(RecordingPrimary.closingAfter(wait)))
            .run(DATASET, target, "m", "chain");

    // then
    assertThat(report.results().getFirst().run().latency()).isLessThan(wait);
  }

  @Test
  void shouldRejectANegativeWait() {
    // when/then
    assertThatThrownBy(
            () -> new FallbackRerun(FALLBACK, RecordingPrimary.closed(), Duration.ofSeconds(-1)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The longest wait is negative: PT-1S");
  }

  @Test
  void shouldRejectABlankFallbackModel() {
    // when/then
    assertThatThrownBy(() -> new FallbackRerun(" ", RecordingPrimary.closed(), MAX_WAIT))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A rerun needs the fallback model's ID");
  }
}
