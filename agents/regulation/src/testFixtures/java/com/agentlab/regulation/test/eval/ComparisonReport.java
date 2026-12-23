package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.EvalReport.Groundedness;
import com.agentlab.platform.eval.MarkdownTable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

record ComparisonReport(VariantRuns runs, String code) {

  private static final List<EvalVariant> VARIANTS = List.of(EvalVariant.values());
  private static final String EACH_RUN = "Passed in each run";
  private static final int EACH_RUN_CELL = 3;
  private static final List<String> OF_A_SET =
      List.of(
          "Variant",
          "Questions",
          "Deciding questions",
          EACH_RUN,
          "Answers that used the graph",
          "Groundedness (uncalibrated)",
          "Cost per question (USD, without the judge)",
          "Time, median",
          "Tokens, median");
  private static final MarkdownTable SET = new MarkdownTable(OF_A_SET);
  private static final MarkdownTable ALL =
      new MarkdownTable(OF_A_SET.stream().filter(name -> !name.equals(EACH_RUN)).toList());
  private static final MarkdownTable DIFFERENCES =
      new MarkdownTable(
          Stream.of(
                  Stream.of("Question", "Deciding"),
                  VARIANTS.stream().map(EvalVariant::toString),
                  Stream.of("Variants differ", "Why it failed"))
              .flatMap(names -> names)
              .toList());

  String text() {
    var first = runs.only(QuestionSet.FIRST);
    var harder = runs.only(QuestionSet.HARDER);
    return Stream.of(
            "## All %d questions".formatted(runs.questions().size()),
            table(ALL, VARIANTS.stream().map(this::cellsOfAll).toList()),
            "## The first %d questions".formatted(first.questions().size()),
            table(SET, VARIANTS.stream().map(variant -> cells(first, variant)).toList()),
            "## The %d harder questions".formatted(harder.questions().size()),
            table(SET, VARIANTS.stream().map(variant -> cells(harder, variant)).toList()),
            "## The rules of ADR-0004",
            new ComparisonRules(runs).text(),
            "## The code of the two loops",
            code,
            "## Where the variants differ, or did not always pass",
            differences())
        .collect(joining("\n\n"));
  }

  private List<String> cellsOfAll(EvalVariant variant) {
    var cells = new ArrayList<>(cells(runs, variant));
    cells.remove(EACH_RUN_CELL);
    return cells;
  }

  private static List<String> cells(VariantRuns runs, EvalVariant variant) {
    var results = runs.resultsOf(variant);
    return List.of(
        variant.toString(),
        AnswerResultsTable.share(runs.passed(variant, runs.questions()), runs.questions().size()),
        AnswerResultsTable.share(runs.passed(variant, runs.deciding()), runs.deciding().size()),
        runs.of(variant).stream()
            .map(run -> String.valueOf(run.results().stream().filter(CaseResult::passed).count()))
            .collect(joining(", ")),
        String.valueOf(
            results.stream()
                .filter(result -> AnswerResultsTable.usedTheGraph(variant, result))
                .count()),
        groundedness(runs.of(variant)),
        AnswerResultsTable.dollars(
            results.stream()
                .map(result -> result.run().cost())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP)),
        AnswerResultsTable.seconds(AnswerResultsTable.median(results, AnswerResultsTable::millis)),
        String.valueOf(AnswerResultsTable.median(results, AnswerResultsTable::tokens)));
  }

  private static String groundedness(List<EvalReport> reports) {
    return reports.stream()
        .map(EvalReport::groundedness)
        .flatMap(Optional::stream)
        .reduce((one, other) ->
            new Groundedness(one.passed() + other.passed(), one.judged() + other.judged()))
        .map(Groundedness::toString)
        .orElse("-");
  }

  private String differences() {
    var deciding = runs.deciding();
    var rows =
        runs.questions().stream()
            .filter(question ->
                VARIANTS.stream()
                    .anyMatch(variant -> runs.passes(variant, question) < VariantRuns.RUNS))
            .map(question -> differenceCells(question, deciding.contains(question)))
            .toList();
    return rows.isEmpty()
        ? "Every variant passed every question in every run."
        : table(DIFFERENCES, rows);
  }

  private List<String> differenceCells(String question, boolean decides) {
    return Stream.of(
            Stream.of(question, AnswerResultsTable.yesOrNo(decides)),
            VARIANTS.stream()
                .map(variant -> runs.passes(variant, question) + "/" + VariantRuns.RUNS),
            Stream.of(
                AnswerResultsTable.yesOrNo(
                    VARIANTS.stream()
                            .map(variant -> runs.passed(variant, question))
                            .distinct()
                            .count()
                        > 1),
                VARIANTS.stream()
                    .flatMap(variant -> reasons(variant, question))
                    .collect(joining("; "))))
        .flatMap(cells -> cells)
        .toList();
  }

  private Stream<String> reasons(EvalVariant variant, String question) {
    return runs.resultsOf(variant).stream()
        .filter(result -> result.evalCase().id().equals(question))
        .flatMap(result -> result.failures().stream())
        .distinct()
        .map(failure -> variant + ": " + failure.replace('|', '/'));
  }

  static String table(MarkdownTable table, List<List<String>> rows) {
    return Stream.concat(
            Stream.of(table.header(), table.separator()),
            rows.stream().map(cells -> "| " + String.join(" | ", cells) + " |"))
        .collect(joining("\n"));
  }
}
