package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.judgedReport;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.timedReport;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ResultsTableTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 17);

  @TempDir Path dir;

  @Test
  void shouldCreateTableWithOneRow() throws IOException {
    // given
    var file = dir.resolve("results.md");

    // when
    ResultsTable.write(file, timedReport("framework", "0.04", 18_200), DAY);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            """
            | Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |
            |---|---|---|---|---|---|---|---|
            | claude-opus-5-5 | framework | 2 | 50.0% | not judged | 0.0400 | 18.2 s | 2026-12-17 |
            """);
  }

  @Test
  void shouldReplaceRowOfSameCombinationAndKeepOthers() throws IOException {
    // given
    var file = dir.resolve("results.md");
    Files.writeString(
        file,
        """
        # Research evals

        | Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |
        |---|---|---|---|---|---|---|---|
        | claude-opus-5-5 | framework | 2 | 0.0% | not judged | 0.0100 | 9.0 s | 2026-12-01 |
        | claude-opus-5-5 | hand_written | 2 | 100.0% | not judged | 0.0200 | 7.5 s | 2026-12-01 |
        """);

    // when
    ResultsTable.write(file, timedReport("framework", "0.04", 18_200), DAY);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            """
            # Research evals

            | Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |
            |---|---|---|---|---|---|---|---|
            | claude-opus-5-5 | framework | 2 | 50.0% | not judged | 0.0400 | 18.2 s | 2026-12-17 |
            | claude-opus-5-5 | hand_written | 2 | 100.0% | not judged | 0.0200 | 7.5 s | 2026-12-01 |
            """);
  }

  @Test
  void shouldAppendRowOfNewCombination() throws IOException {
    // given
    var file = dir.resolve("results.md");
    ResultsTable.write(file, timedReport("framework", "0.04", 18_200), DAY);

    // when
    ResultsTable.write(file, timedReport("hand_written", "0.05", 900), DAY);

    // then
    assertThat(Files.readAllLines(file))
        .containsExactly(
            "| Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency"
                + " | Run |",
            "|---|---|---|---|---|---|---|---|",
            "| claude-opus-5-5 | framework | 2 | 50.0% | not judged | 0.0400 | 18.2 s | 2026-12-17 |",
            "| claude-opus-5-5 | hand_written | 2 | 50.0% | not judged | 0.0500 | 0.9 s | 2026-12-17 |");
  }

  @Test
  void shouldShowJudgePassesOutOfJudgedCases() throws IOException {
    // given
    var file = dir.resolve("results.md");

    // when
    ResultsTable.write(file, judgedReport(12, 1, 1, 2), DAY);

    // then
    assertThat(Files.readAllLines(file).getLast())
        .isEqualTo(
            "| claude-opus-5-5 | framework | 16 | 100.0% | 12/14 | 0.0000 | 1.0 s"
                + " | 2026-12-17 |");
  }

  @Test
  void shouldHeadTheTableWithThePublicHeader() throws IOException {
    // given
    var file = dir.resolve("results.md");

    // when
    ResultsTable.write(file, timedReport("framework", "0.04", 18_200), DAY);

    // then
    assertThat(Files.readAllLines(file).getFirst()).isEqualTo(ResultsTable.HEADER);
  }
}
