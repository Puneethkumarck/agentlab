package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.LANGGRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.ONE_SEARCH;
import static com.agentlab.regulation.test.eval.EvalVariant.SEARCH;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.KEY;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.runs;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ComparisonReportTest {

  private static final List<String> ALL = List.of("direct", "deciding", "far", "near");
  private static final List<String> NONE = List.of();
  private static final String CODE = "The code.";

  @Test
  void shouldCountAQuestionThatPassedInTwoOfThreeRuns() {
    // given
    var most = List.of("direct", "far");
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, NONE, List.of("direct"), NONE),
            SEARCH, runs(SEARCH, ALL, most, ALL),
            GRAPH, runs(GRAPH, ALL, ALL, ALL),
            LANGGRAPH, runs(LANGGRAPH, ALL, most, most));

    // when
    var text = new ComparisonReport(new VariantRuns(KEY, runs), CODE).text();

    // then
    assertThat(text)
        .contains(
            "| one-search | 0/4 (0%) | 0/2 (0%) | 0 | - | 0.0200 | 4.0 s | 1000 |",
            "| search | 4/4 (100%) | 2/2 (100%) | 0 | - | 0.0200 | 4.0 s | 1000 |",
            "| graph | 4/4 (100%) | 2/2 (100%) | 12 | - | 0.0200 | 4.0 s | 1000 |",
            "| langgraph | 2/4 (50%) | 1/2 (50%) | 12 | - | 0.0200 | 4.0 s | 1000 |");
  }

  @Test
  void shouldShowEachSetOfQuestionsApart() {
    // given
    var first = List.of("direct", "deciding");
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, NONE, NONE, NONE),
            SEARCH, runs(SEARCH, ALL, first, first),
            GRAPH, runs(GRAPH, ALL, ALL, ALL),
            LANGGRAPH, runs(LANGGRAPH, ALL, ALL, ALL));

    // when
    var text = new ComparisonReport(new VariantRuns(KEY, runs), CODE).text();

    // then
    assertThat(text)
        .containsSubsequence(
            "## All 4 questions",
            "## The first 2 questions",
            "| search | 2/2 (100%) | 1/1 (100%) | 2, 2, 2 | 0 | - | 0.0200 | 4.0 s | 1000 |",
            "## The 2 harder questions",
            "| search | 0/2 (0%) | 0/1 (0%) | 2, 0, 0 | 0 | - | 0.0200 | 4.0 s | 1000 |");
  }

  @Test
  void shouldNameTheQuestionsThatDifferOrDidNotAlwaysPass() {
    // given
    var withoutDeciding = List.of("direct", "far", "near");
    var withoutDirect = List.of("deciding", "far", "near");
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, ALL, withoutDeciding, withoutDeciding),
            SEARCH, runs(SEARCH, withoutDirect, ALL, ALL),
            GRAPH, runs(GRAPH, ALL, ALL, ALL),
            LANGGRAPH, runs(LANGGRAPH, ALL, ALL, ALL));

    // when
    var text = new ComparisonReport(new VariantRuns(KEY, runs), CODE).text();

    // then
    assertThat(text)
        .contains(
            "| direct | no | 3/3 | 2/3 | 3/3 | 3/3 | no | search: not cited |",
            "| deciding | yes | 1/3 | 3/3 | 3/3 | 3/3 | yes | one-search: not cited |")
        .doesNotContain("| far |");
  }

  @Test
  void shouldListNoQuestionThatAlwaysPassedEverywhere() {
    // given
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, ALL, ALL, ALL),
            SEARCH, runs(SEARCH, ALL, ALL, ALL),
            GRAPH, runs(GRAPH, ALL, ALL, ALL),
            LANGGRAPH, runs(LANGGRAPH, ALL, ALL, ALL));

    // when
    var text = new ComparisonReport(new VariantRuns(KEY, runs), CODE).text();

    // then
    assertThat(text)
        .contains("Every variant passed every question in every run.", CODE)
        .doesNotContain("| direct |");
  }
}
