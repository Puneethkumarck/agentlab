package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answer;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.citing;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.notFound;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.pause;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.reportPassing;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.timed;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.writtenBy;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.JUDGE_MODEL;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.evidence;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.judging;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.throwingOnce;
import static com.agentlab.platform.eval.test.fixtures.JudgeFixtures.verdict;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.JudgeVerdict.Result;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class EvalRunnerTest {

  private static final EvalDataset.Gate GATE = new EvalDataset.Gate("claude-opus-5-5", "framework");
  private static final BigDecimal CAP = new BigDecimal("1.00");

  @Test
  void shouldRunTargetOncePerCaseInDatasetOrder() {
    // given
    var asked = new ArrayList<String>();
    var dataset =
        new EvalDataset(
            "research", 0.8, CAP, GATE, List.of(answered("a"), answered("b"), answered("c")));

    // when
    var report =
        new EvalRunner()
            .run(
                dataset,
                evalCase -> {
                  asked.add(evalCase.id());
                  return answer("Paris");
                },
                "claude-opus-5-5",
                "framework");

    // then
    assertThat(asked).containsExactly("a", "b", "c");
    assertThat(report.results())
        .extracting(result -> result.evalCase().id())
        .containsExactly("a", "b", "c");
  }

  @Test
  void shouldStopWhenCostCrossesCap() {
    // given
    var asked = new ArrayList<String>();
    var dataset =
        new EvalDataset(
            "research",
            0.8,
            new BigDecimal("0.10"),
            GATE,
            List.of(answered("a"), answered("b"), answered("c")));

    // when/then
    assertThatThrownBy(() ->
            new EvalRunner()
                .run(
                    dataset,
                    evalCase -> {
                      asked.add(evalCase.id());
                      return timed(true, "0.06", 1);
                    },
                    "m",
                    "framework"))
        .isInstanceOf(CostCapExceededException.class)
        .hasMessage(
            "Eval run for research stopped at its cost cap of 0.10 USD: 0.12 USD spent after 2"
                + " of 3 cases");
    assertThat(asked).containsExactly("a", "b");
  }

  @Test
  void shouldRunEveryCaseUnderCostCap() {
    // given
    var dataset =
        new EvalDataset(
            "research",
            0.8,
            new BigDecimal("0.10"),
            GATE,
            List.of(answered("a"), answered("b"), answered("c")));

    // when
    var report = new EvalRunner().run(dataset, ignored -> timed(true, "0.03", 1), "m", "framework");

    // then
    assertThat(report.results()).hasSize(3);
  }

  @Test
  void shouldRecordEveryFailedCheckOfACase() {
    // given
    var evalCase =
        new EvalCase(
            "facts",
            "When?",
            "NOT_FOUND",
            null,
            null,
            null,
            List.of("1998"),
            false,
            null,
            null,
            null);
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(evalCase));

    // when
    var report = new EvalRunner().run(dataset, ignored -> answer("Paris"), "m", "framework");

    // then
    assertThat(report.results().getFirst().failures())
        .containsExactly("outcome: expected NOT_FOUND, got ANSWERED", "facts: missing 1998");
  }

  @Test
  void shouldMeasureLatencyOfEachCase() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a")));

    // when
    var report =
        new EvalRunner()
            .run(
                dataset,
                ignored -> {
                  pause(Duration.ofMillis(20));
                  return answer("Paris");
                },
                "m",
                "framework");

    // then
    assertThat(report.results().getFirst().run().latency())
        .isGreaterThanOrEqualTo(Duration.ofMillis(20));
  }

  @Test
  void shouldGivePassRateMeanCostAndNearestRankP95() {
    // given
    var results = new ArrayList<CaseResult>();
    for (var i = 1; i <= 20; i++) {
      results.add(
          new CaseResult(
              answered("c" + i),
              timed(i <= 16, i == 1 ? "0.30" : "0.10", i * 100L),
              i <= 16 ? List.of() : List.of("outcome")));
    }

    // when
    var report = new EvalReport("research", "m", "framework", results);

    // then
    assertThat(report.passRate()).isEqualTo(0.8);
    assertThat(report.meanCost()).isEqualByComparingTo("0.11");
    assertThat(report.p95Latency()).isEqualTo(Duration.ofMillis(1900));
  }

  @Test
  void shouldGiveZerosForEmptyReport() {
    // when
    var report = new EvalReport("research", "m", "framework", List.of());

    // then
    assertThat(report.passRate()).isZero();
    assertThat(report.meanCost()).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(report.p95Latency()).isEqualTo(Duration.ZERO);
  }

  @Test
  void shouldFailGateBelowThresholdOnGatedCombination() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of());
    var report = reportPassing(11, 15, "claude-opus-5-5", "FRAMEWORK");

    // when
    var verdict = PassRateGate.check(dataset, report);

    // then
    assertThat(verdict)
        .isEqualTo(
            new PassRateGate.Verdict(
                false,
                "Pass rate 73.3% is below the threshold 80% for claude-opus-5-5 with the framework"
                    + " loop"));
  }

  @Test
  void shouldPassGateAtThreshold() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of());
    var report = reportPassing(12, 15, "claude-opus-5-5", "framework");

    // when
    var verdict = PassRateGate.check(dataset, report);

    // then
    assertThat(verdict)
        .isEqualTo(
            new PassRateGate.Verdict(
                true,
                "Pass rate 80.0% meets the threshold 80% for claude-opus-5-5 with the framework"
                    + " loop"));
  }

  @Test
  void shouldOnlyReportOtherCombination() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of());
    var report = reportPassing(5, 15, "qwen3:8b", "framework");

    // when
    var verdict = PassRateGate.check(dataset, report);

    // then
    assertThat(verdict)
        .isEqualTo(
            new PassRateGate.Verdict(
                true,
                "Pass rate 33.3% reported only: the gate applies to claude-opus-5-5 with the"
                    + " framework loop"));
  }

  @Test
  void shouldJudgeOnlyAnsweredCases() {
    // given
    var judge = judging(Result.PASS, "0.01");
    var dataset =
        new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a"), answered("b")));

    // when
    var report =
        new EvalRunner(judge)
            .run(
                dataset,
                evalCase -> evalCase.id().equals("a") ? citing(List.of(0), 1) : notFound(),
                "m",
                "framework");

    // then
    assertThat(judge.inputs()).hasSize(1);
    assertThat(report.results())
        .extracting(result -> result.judgement() == null ? null : result.judgement().verdict())
        .containsExactly(verdict(Result.PASS, "0.01"), null);
  }

  @Test
  void shouldGiveJudgeTheAnswerAndOnlyTheCitedSourcesInCitationOrder() {
    // given
    var judge = judging(Result.PASS, "0");
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a")));

    // when
    new EvalRunner(judge).run(dataset, ignored -> citing(List.of(2, 0, 2, 7), 3), "m", "framework");

    // then
    assertThat(judge.inputs())
        .containsExactly(new JudgeInput("answer", List.of(evidence(2), evidence(0))));
  }

  @Test
  void shouldKeepCasePassedWhenJudgeFailsIt() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a")));

    // when
    var report =
        new EvalRunner(judging(Result.FAIL, "0"))
            .run(dataset, ignored -> answer("Paris"), "m", "framework");

    // then
    assertThat(report.passRate()).isEqualTo(1.0);
    assertThat(report.results().getFirst().judgement().verdict().result()).isEqualTo(Result.FAIL);
  }

  @Test
  void shouldRecordJudgeErrorWhenJudgeThrowsAndJudgeTheRest() {
    // given
    var judge = throwingOnce("judge model answered 503", Result.PASS);
    var dataset =
        new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a"), answered("b")));

    // when
    var report = new EvalRunner(judge).run(dataset, ignored -> answer("Paris"), "m", "framework");

    // then
    assertThat(report.results())
        .extracting(result -> result.judgement().verdict())
        .containsExactly(
            new JudgeVerdict(
                Result.ERROR,
                "judge failed: IllegalStateException: judge model answered 503",
                "v1",
                BigDecimal.ZERO),
            verdict(Result.PASS, "0"));
  }

  @Test
  void shouldCountJudgeCostTowardCostCap() {
    // given
    var asked = new ArrayList<String>();
    var dataset =
        new EvalDataset(
            "research",
            0.8,
            new BigDecimal("0.10"),
            GATE,
            List.of(answered("a"), answered("b"), answered("c")));

    // when/then
    assertThatThrownBy(() ->
            new EvalRunner(judging(Result.PASS, "0.02"))
                .run(
                    dataset,
                    evalCase -> {
                      asked.add(evalCase.id());
                      return timed(true, "0.04", 1);
                    },
                    "m",
                    "framework"))
        .isInstanceOf(CostCapExceededException.class)
        .hasMessageContaining("0.12 USD spent after 2 of 3 cases");
    assertThat(asked).containsExactly("a", "b");
  }

  @Test
  void shouldAddJudgeCostToMeanCost() {
    // given
    var dataset =
        new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a"), answered("b")));

    // when
    var report =
        new EvalRunner(judging(Result.PASS, "0.02"))
            .run(
                dataset,
                evalCase ->
                    evalCase.id().equals("a") ? timed(true, "0.04", 1) : timed(false, "0.04", 1),
                "m",
                "framework");

    // then
    assertThat(report.meanCost()).isEqualByComparingTo("0.05");
  }

  @Test
  void shouldNotJudgeWithoutJudge() {
    // given
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a")));

    // when
    var report = new EvalRunner().run(dataset, ignored -> answer("Paris"), "m", "framework");

    // then
    assertThat(report.results().getFirst().judgement()).isNull();
    assertThat(report.groundedness()).isEmpty();
  }

  @Test
  void shouldNotLetTheJudgeGradeAnAnswerItsOwnModelWrote() {
    // given
    var judge = judging(Result.PASS, "0.01");
    var dataset = new EvalDataset("research", 0.8, CAP, GATE, List.of(answered("a")));

    // when
    var report =
        new EvalRunner(judge).run(dataset, ignored -> writtenBy(JUDGE_MODEL), "m", "framework");

    // then
    assertThat(judge.inputs()).isEmpty();
    assertThat(report.results().getFirst().judgement().verdict())
        .isEqualTo(
            new JudgeVerdict(
                Result.ERROR,
                "not judged: the judge's own model judge-model wrote part of the answer (AG-E6)",
                "v1",
                BigDecimal.ZERO));
  }

  @Test
  void shouldHandEachCaseResultOnAsItEndsEvenWhenTheCapStopsTheRun() {
    // given
    var ended = new ArrayList<String>();
    var dataset =
        new EvalDataset(
            "research",
            0.8,
            new BigDecimal("0.10"),
            GATE,
            List.of(answered("a"), answered("b"), answered("c")));

    // when/then
    assertThatThrownBy(() ->
            new EvalRunner(judging(Result.PASS, "0"))
                .run(
                    dataset,
                    ignored -> timed(true, "0.06", 1),
                    "m",
                    "framework",
                    result ->
                        ended.add(result.evalCase().id() + ":" + (result.judgement() != null))))
        .isInstanceOf(CostCapExceededException.class);
    assertThat(ended).containsExactly("a:true", "b:true");
  }
}
