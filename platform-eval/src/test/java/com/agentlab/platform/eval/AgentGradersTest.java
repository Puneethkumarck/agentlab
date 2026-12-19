package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answer;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.notFound;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.judging;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.measuring;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.JudgeVerdict.Result;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class AgentGradersTest {

  private static final EvalDataset DATASET =
      new EvalDataset(
          "newsdesk",
          0.8,
          new BigDecimal("1.00"),
          new EvalDataset.Gate("m", "chain"),
          List.of(answered("day")));

  @Test
  void shouldGradeOnlyWithTheAgentsGraders() {
    // given
    Grader agentGrader = (evalCase, run) -> Optional.of("selection: " + run.outcome());

    // when
    var report =
        new EvalRunner(List.of(agentGrader), null, null)
            .run(DATASET, ignored -> notFound(), "m", "chain");

    // then
    assertThat(report.results().getFirst().failures()).containsExactly("selection: NOT_FOUND");
  }

  @Test
  void shouldCarryTheMetricsOfEveryGraderWithoutFailingTheCase() {
    // given
    var graders = List.of(measuring("precision", 0.75), measuring("recall", 0.5));

    // when
    var report =
        new EvalRunner(graders, null, null).run(DATASET, ignored -> answer("Paris"), "m", "chain");

    // then
    assertThat(report.results().getFirst())
        .usingRecursiveComparison()
        .ignoringFields("run.latency")
        .isEqualTo(
            new CaseResult(
                answered("day"),
                answer("Paris"),
                List.of(),
                null,
                Map.of("precision", 0.75, "recall", 0.5),
                null));
  }

  @Test
  void shouldCarryNoMetricsFromTheBuiltInGraders() {
    // when
    var report = new EvalRunner().run(DATASET, ignored -> answer("Paris"), "m", "chain");

    // then
    assertThat(report.results().getFirst().metrics()).isEmpty();
  }

  @Test
  void shouldRejectTwoGradersGivingTheSameMetricBeforePayingTheJudge() {
    // given
    var judge = judging(Result.PASS, "0.01");
    var runner =
        new EvalRunner(
            List.of(measuring("precision", 0.75), measuring("precision", 0.5)), judge, null);

    // when/then
    assertThatThrownBy(() -> runner.run(DATASET, ignored -> answer("Paris"), "m", "chain"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Eval case day: two graders give the metric precision");
    assertThat(judge.inputs()).isEmpty();
  }

  @Test
  void shouldRejectAnEmptyListOfGraders() {
    // when/then
    assertThatThrownBy(() -> new EvalRunner(List.of(), null, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("An eval runner needs at least one grader");
  }
}
