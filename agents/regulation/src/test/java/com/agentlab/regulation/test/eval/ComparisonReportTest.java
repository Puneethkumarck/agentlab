package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.ONE_SEARCH;
import static com.agentlab.regulation.test.eval.EvalVariant.SEARCH;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.KEY;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.runs;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ComparisonReportTest {

  private static final List<String> ALL = List.of("direct", "deciding");
  private static final List<String> NONE = List.of();

  @Test
  void shouldCountAQuestionThatPassedInTwoOfThreeRuns() {
    // given
    var report =
        new ComparisonReport(
            KEY,
            Map.of(
                ONE_SEARCH, runs(ONE_SEARCH, NONE, List.of("direct"), NONE),
                SEARCH, runs(SEARCH, ALL, List.of("direct"), ALL),
                GRAPH, runs(GRAPH, ALL, ALL, ALL)));

    // when
    var text = report.text();

    // then
    assertThat(text)
        .contains(
            "| one-search | 0/2 (0%) | 0/1 (0%) | 0, 1, 0 | 0 | - | 0.0200 | 4.0 s | 1000 |",
            "| search | 2/2 (100%) | 1/1 (100%) | 2, 1, 2 | 0 | - | 0.0200 | 4.0 s | 1000 |",
            "| graph | 2/2 (100%) | 1/1 (100%) | 2, 2, 2 | 6 | - | 0.0200 | 4.0 s | 1000 |");
  }

  @Test
  void shouldNameTheQuestionsThatDifferOrDidNotAlwaysPass() {
    // given
    var report =
        new ComparisonReport(
            KEY,
            Map.of(
                ONE_SEARCH, runs(ONE_SEARCH, ALL, List.of("direct"), List.of("direct")),
                SEARCH, runs(SEARCH, List.of("deciding"), ALL, ALL),
                GRAPH, runs(GRAPH, ALL, ALL, ALL)));

    // when
    var text = report.text();

    // then
    assertThat(text)
        .contains(
            "| direct | no | 3/3 | 2/3 | 3/3 | no | search: not cited |",
            "| deciding | yes | 1/3 | 3/3 | 3/3 | yes | one-search: not cited |");
  }

  @Test
  void shouldListNoQuestionThatAlwaysPassedEverywhere() {
    // given
    var report =
        new ComparisonReport(
            KEY,
            Map.of(
                ONE_SEARCH, runs(ONE_SEARCH, ALL, ALL, ALL),
                SEARCH, runs(SEARCH, ALL, ALL, ALL),
                GRAPH, runs(GRAPH, ALL, ALL, ALL)));

    // when
    var text = report.text();

    // then
    assertThat(text)
        .contains("Every variant passed every question in every run.")
        .doesNotContain("| direct |");
  }

  @Test
  void shouldLeaveTheDefaultToTheOwnerWhenTheGraphIsNotBetter() {
    // given
    var report =
        new ComparisonReport(
            KEY,
            Map.of(
                ONE_SEARCH, runs(ONE_SEARCH, NONE, NONE, NONE),
                SEARCH, runs(SEARCH, ALL, ALL, ALL),
                GRAPH, runs(GRAPH, ALL, ALL, ALL)));

    // when
    var text = report.text();

    // then
    assertThat(text)
        .contains(
            "`graph` passed 1 of the 1 deciding questions and `search` 1. The graph is **not"
                + " better**, so the owner decides on the default.");
  }

  @Test
  void shouldKeepTheGraphAsDefaultWhenItIsBetter() {
    // given
    var report =
        new ComparisonReport(
            KEY,
            Map.of(
                ONE_SEARCH, runs(ONE_SEARCH, NONE, NONE, NONE),
                SEARCH, runs(SEARCH, ALL, List.of("direct"), List.of("direct")),
                GRAPH, runs(GRAPH, ALL, ALL, ALL)));

    // when
    var text = report.text();

    // then
    assertThat(text)
        .contains(
            "`graph` passed 1 of the 1 deciding questions and `search` 0. The graph is **better**,"
                + " so it stays the default.");
  }
}
