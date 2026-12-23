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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ComparisonRulesTest {

  private static final List<String> ALL = List.of("direct", "deciding", "far", "near");

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "direct,deciding,far,near|`langgraph` passed 4 of the 4 questions and `graph` 4. It passed every deciding question that `graph` passed. So it **counts as equal** to `graph`.",
        "deciding,far,near|`langgraph` passed 3 of the 4 questions and `graph` 4. It passed every deciding question that `graph` passed. So it **counts as equal** to `graph`.",
        "deciding,far|`langgraph` passed 2 of the 4 questions and `graph` 4. It passed every deciding question that `graph` passed. So it **does not count as equal** to `graph`.",
        "direct,far,near|`langgraph` passed 3 of the 4 questions and `graph` 4. It failed deciding questions that `graph` passed: deciding. So it **does not count as equal** to `graph`.",
      })
  void shouldSayWhetherLanggraphCountsAsEqual(String passed, String sentence) {
    // given
    var ofLanggraph = List.of(passed.split(","));
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, ALL, ALL, ALL),
            SEARCH, runs(SEARCH, ALL, ALL, ALL),
            GRAPH, runs(GRAPH, ALL, ALL, ALL),
            LANGGRAPH, runs(LANGGRAPH, ofLanggraph, ofLanggraph, ofLanggraph));

    // when
    var text = new ComparisonRules(new VariantRuns(KEY, runs)).text();

    // then
    assertThat(text).contains(sentence + " It does not become the default either way.");
  }

  @Test
  void shouldNotHoldADecidingQuestionAgainstLanggraphThatGraphFailsToo() {
    // given
    var withoutFar = List.of("direct", "deciding", "near");
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, ALL, ALL, ALL),
            SEARCH, runs(SEARCH, ALL, ALL, ALL),
            GRAPH, runs(GRAPH, withoutFar, withoutFar, withoutFar),
            LANGGRAPH, runs(LANGGRAPH, withoutFar, withoutFar, withoutFar));

    // when
    var text = new ComparisonRules(new VariantRuns(KEY, runs)).text();

    // then
    assertThat(text).contains("So it **counts as equal** to `graph`.");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "far|far|`graph` passed 1 of the 1 and `search` 1. That is a tie, so **nothing changes**: `graph` stays the default.",
        "far|deciding|`graph` passed 1 of the 1 and `search` 0. So the measurement **supports the default** the owner chose.",
        "deciding|far|`graph` passed 0 of the 1 and `search` 1. So **the owner decides on the default again**.",
        "far|deciding,far|`graph` passed 1 of the 1 and `search` 1. That is a tie, so **nothing changes**: `graph` stays the default.",
      })
  void shouldCompareGraphWithSearchOnTheHarderDecidingQuestionsAlone(
      String ofGraph, String ofSearch, String sentence) {
    // given
    var graph = List.of(ofGraph.split(","));
    var search = List.of(ofSearch.split(","));
    var runs =
        Map.of(
            ONE_SEARCH, runs(ONE_SEARCH, ALL, ALL, ALL),
            SEARCH, runs(SEARCH, search, search, search),
            GRAPH, runs(GRAPH, graph, graph, graph),
            LANGGRAPH, runs(LANGGRAPH, ALL, ALL, ALL));

    // when
    var text = new ComparisonRules(new VariantRuns(KEY, runs)).text();

    // then
    assertThat(text).contains("On the harder deciding questions " + sentence);
  }
}
