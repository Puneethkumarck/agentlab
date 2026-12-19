package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.PINNED;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.EvalReport;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DigestResultsTableTest {

  private static final LocalDate DAY = LocalDate.parse("2026-12-19");
  private static final String HEAD =
      """
      | Variant | Model | Passes | Precision | Recall | Category accuracy | Groundedness (uncalibrated) \
      | Cost per digest (USD) | Median latency | Slowest | Cache read tokens | Cache write tokens \
      | Editor pass rate | Rewrites per run | Complete | Run |
      |---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
      """;
  private static final String DAYS_HEAD =
      """

      | Variant | Model | Day | Passed | Precision | Recall | Category accuracy |
      |---|---|---|---|---|---|---|
      """;

  @TempDir Path dir;
  private Path file;

  @BeforeEach
  void file() {
    file = dir.resolve("results.md");
  }

  @Test
  void shouldWriteARowWithDashesForNumbersNoDayHas() throws IOException {
    // given
    var report =
        new EvalReport(
            "newsdesk",
            PINNED,
            "baseline",
            List.of(
                result(
                    "2026-02-10",
                    3000,
                    "0.03",
                    true,
                    Map.of(SelectionGrader.PRECISION, 1.0, SelectionGrader.RECALL, 0.5)),
                result("2026-02-13", 1000, "0.01", true, Map.of()),
                result(
                    "2026-02-17",
                    8000,
                    "0.05",
                    false,
                    Map.of(SelectionGrader.PRECISION, 0.5, SelectionGrader.RECALL, 1.0))));

    // when
    DigestResultsTable.write(file, report, DAY);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            HEAD
                + "| baseline | claude-opus-5-5 | 2/3 | 0.75 | 0.75 | - | - | 0.0300 | 3.0 s | 8.0 s"
                + " | 4000 | 8000 | - | - | yes | 2026-12-19 |\n"
                + DAYS_HEAD
                + "| baseline | claude-opus-5-5 | 2026-02-10 | yes | 1.00 | 0.50 | - |\n"
                + "| baseline | claude-opus-5-5 | 2026-02-13 | yes | - | - | - |\n"
                + "| baseline | claude-opus-5-5 | 2026-02-17 | no | 0.50 | 1.00 | - |\n");
  }

  @Test
  void shouldShowTheEditorsNumbersAndTheMiddleOfAnEvenNumberOfDays() throws IOException {
    // given
    var report =
        new EvalReport(
            "newsdesk",
            PINNED,
            "evaluator-optimizer",
            List.of(
                result(
                    "2026-02-10",
                    1000,
                    "0.02",
                    true,
                    Map.of(DigestResultsTable.EDITOR_PASS, 1.0, DigestResultsTable.REWRITES, 2.0)),
                result(
                    "2026-02-17",
                    2000,
                    "0.02",
                    true,
                    Map.of(
                        DigestResultsTable.EDITOR_PASS, 0.0, DigestResultsTable.REWRITES, 1.0))));

    // when
    DigestResultsTable.write(file, report, DAY);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            HEAD
                + "| evaluator-optimizer | claude-opus-5-5 | 2/2 | - | - | - | - | 0.0200 | 1.5 s"
                + " | 2.0 s | 1500 | 3000 | 0.50 | 1.50 | yes | 2026-12-19 |\n"
                + DAYS_HEAD
                + "| evaluator-optimizer | claude-opus-5-5 | 2026-02-10 | yes | - | - | - |\n"
                + "| evaluator-optimizer | claude-opus-5-5 | 2026-02-17 | yes | - | - | - |\n");
  }

  @Test
  void shouldMarkARowIncompleteNamingTheDaysThatStayedOnTheFallbackModel() throws IOException {
    // given
    var rerun = new ModelSwitch(ModelSwitch.Status.RERUN, BigDecimal.ONE);
    var again = new ModelSwitch(ModelSwitch.Status.SWITCHED_AGAIN, BigDecimal.ONE);
    var notRerun = new ModelSwitch(ModelSwitch.Status.NOT_RERUN, BigDecimal.ZERO);
    var report =
        new EvalReport(
            "newsdesk",
            PINNED,
            "baseline",
            List.of(
                result("2026-02-10", 1000, "0.02", true, Map.of(), rerun),
                result("2026-02-17", 1000, "0.02", true, Map.of(), again),
                result("2026-02-20", 1000, "0.02", true, Map.of(), notRerun)));

    // when
    DigestResultsTable.write(file, report, DAY);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            HEAD
                + "| baseline | claude-opus-5-5 | 3/3 | - | - | - | - | 0.0200 | 1.0 s | 1.0 s"
                + " | 1000 | 2000 | - | - | no: 2026-02-17, 2026-02-20 | 2026-12-19 |\n"
                + DAYS_HEAD
                + "| baseline | claude-opus-5-5 | 2026-02-10 | yes | - | - | - |\n"
                + "| baseline | claude-opus-5-5 | 2026-02-17 | yes | - | - | - |\n"
                + "| baseline | claude-opus-5-5 | 2026-02-20 | yes | - | - | - |\n");
  }

  @Test
  void shouldRefuseARunOfNoDays() {
    // given
    var report = new EvalReport("newsdesk", PINNED, "baseline", List.of());

    // when/then
    assertThatThrownBy(() -> DigestResultsTable.write(file, report, DAY))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("An eval run of no days has no row");
  }
}
