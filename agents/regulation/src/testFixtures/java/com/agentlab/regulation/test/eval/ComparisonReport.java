package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.SEARCH;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.EvalReport.Groundedness;
import com.agentlab.platform.eval.MarkdownTable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

record ComparisonReport(AnswerKey key, Map<EvalVariant, List<EvalReport>> runs) {

  static final int RUNS = 3;
  private static final int NEEDED = 2;
  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Variant",
              "All questions",
              "Deciding questions",
              "Passed in each run",
              "Answers that used the graph",
              "Groundedness (uncalibrated)",
              "Cost per question (USD, without the judge)",
              "Time, median",
              "Tokens, median"));
  private static final MarkdownTable DIFFERENCES =
      new MarkdownTable(
          List.of(
              "Question",
              "Deciding",
              "one-search",
              "search",
              "graph",
              "Variants differ",
              "Why it failed"));

  String text() {
    return Stream.of(
            table(TABLE, Arrays.stream(EvalVariant.values()).map(this::cells).toList()),
            "## The rule for the default\n\n" + rule(),
            "## Where the variants differ, or did not always pass\n\n" + differences())
        .collect(joining("\n\n"));
  }

  private List<String> cells(EvalVariant variant) {
    var results = resultsOf(variant);
    return List.of(
        variant.toString(),
        AnswerResultsTable.share(passed(variant, questions()), questions().size()),
        AnswerResultsTable.share(passed(variant, deciding()), deciding().size()),
        runs.get(variant).stream()
            .map(run -> String.valueOf(run.results().stream().filter(CaseResult::passed).count()))
            .collect(joining(", ")),
        String.valueOf(
            results.stream()
                .filter(result -> AnswerResultsTable.usedTheGraph(variant, result))
                .count()),
        groundedness(variant),
        AnswerResultsTable.dollars(
            results.stream()
                .map(result -> result.run().cost())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP)),
        AnswerResultsTable.seconds(AnswerResultsTable.median(results, AnswerResultsTable::millis)),
        String.valueOf(AnswerResultsTable.median(results, AnswerResultsTable::tokens)));
  }

  private String groundedness(EvalVariant variant) {
    return runs.get(variant).stream()
        .map(EvalReport::groundedness)
        .flatMap(Optional::stream)
        .reduce((one, other) ->
            new Groundedness(one.passed() + other.passed(), one.judged() + other.judged()))
        .map(Groundedness::toString)
        .orElse("-");
  }

  private String rule() {
    var graph = passed(GRAPH, deciding());
    var search = passed(SEARCH, deciding());
    return "`graph` passed %d of the %d deciding questions and `search` %d. The graph is %s"
        .formatted(
            graph,
            deciding().size(),
            search,
            graph > search
                ? "**better**, so it stays the default."
                : "**not better**, so the owner decides on the default.");
  }

  private String differences() {
    var rows =
        questions().stream()
            .filter(question ->
                Arrays.stream(EvalVariant.values())
                    .anyMatch(variant -> passes(variant, question) < RUNS))
            .map(this::differenceCells)
            .toList();
    return rows.isEmpty()
        ? "Every variant passed every question in every run."
        : table(DIFFERENCES, rows);
  }

  private List<String> differenceCells(String question) {
    var variants = EvalVariant.values();
    return Stream.of(
            Stream.of(question, AnswerResultsTable.yesOrNo(deciding().contains(question))),
            Arrays.stream(variants).map(variant -> passes(variant, question) + "/" + RUNS),
            Stream.of(
                AnswerResultsTable.yesOrNo(
                    Arrays.stream(variants)
                            .map(variant -> passes(variant, question) >= NEEDED)
                            .distinct()
                            .count()
                        > 1),
                Arrays.stream(variants)
                    .flatMap(variant -> reasons(variant, question))
                    .collect(joining("; "))))
        .flatMap(cells -> cells)
        .toList();
  }

  private Stream<String> reasons(EvalVariant variant, String question) {
    return resultsOf(variant).stream()
        .filter(result -> result.evalCase().id().equals(question))
        .flatMap(result -> result.failures().stream())
        .distinct()
        .map(failure -> variant + ": " + failure.replace('|', '/'));
  }

  private long passed(EvalVariant variant, List<String> questions) {
    return questions.stream().filter(question -> passes(variant, question) >= NEEDED).count();
  }

  private long passes(EvalVariant variant, String question) {
    return resultsOf(variant).stream()
        .filter(result -> result.evalCase().id().equals(question))
        .filter(CaseResult::passed)
        .count();
  }

  private List<CaseResult> resultsOf(EvalVariant variant) {
    return runs.get(variant).stream().flatMap(run -> run.results().stream()).toList();
  }

  private List<String> questions() {
    return runs.get(GRAPH).getFirst().results().stream()
        .map(result -> result.evalCase().id())
        .toList();
  }

  private List<String> deciding() {
    return runs.get(GRAPH).getFirst().results().stream()
        .filter(result -> key.of(result.evalCase()).decides())
        .map(result -> result.evalCase().id())
        .toList();
  }

  private static String table(MarkdownTable table, List<List<String>> rows) {
    return Stream.concat(
            Stream.of(table.header(), table.separator()),
            rows.stream().map(cells -> "| " + String.join(" | ", cells) + " |"))
        .collect(joining("\n"));
  }
}
