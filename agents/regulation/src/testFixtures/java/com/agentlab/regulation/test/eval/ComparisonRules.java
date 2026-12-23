package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.LANGGRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.SEARCH;

record ComparisonRules(VariantRuns runs) {

  private static final int FEWER_AT_MOST = 1;

  String text() {
    return "- %s%n- %s".formatted(ofLanggraph(), ofTheDefault());
  }

  private String ofLanggraph() {
    var questions = runs.questions();
    var passed = runs.passed(LANGGRAPH, questions);
    var byGraph = runs.passed(GRAPH, questions);
    var lost =
        runs.deciding().stream()
            .filter(question -> runs.passed(GRAPH, question))
            .filter(question -> !runs.passed(LANGGRAPH, question))
            .toList();
    var equal = passed >= byGraph - FEWER_AT_MOST && lost.isEmpty();
    return """
    `langgraph` passed %d of the %d questions and `graph` %d. %s So it **%s** to `graph`. \
    It does not become the default either way.\
    """
        .formatted(
            passed,
            questions.size(),
            byGraph,
            lost.isEmpty()
                ? "It passed every deciding question that `graph` passed."
                : "It failed deciding questions that `graph` passed: %s."
                    .formatted(String.join(", ", lost)),
            equal ? "counts as equal" : "does not count as equal");
  }

  private String ofTheDefault() {
    var harder = runs.only(QuestionSet.HARDER);
    var deciding = harder.deciding();
    var graph = harder.passed(GRAPH, deciding);
    var search = harder.passed(SEARCH, deciding);
    return "On the harder deciding questions `graph` passed %d of the %d and `search` %d. %s"
        .formatted(graph, deciding.size(), search, consequence(Long.compare(graph, search)));
  }

  private static String consequence(int graphAgainstSearch) {
    if (graphAgainstSearch > 0) {
      return "So the measurement **supports the default** the owner chose.";
    }
    return graphAgainstSearch < 0
        ? "So **the owner decides on the default again**."
        : "That is a tie, so **nothing changes**: `graph` stays the default.";
  }
}
