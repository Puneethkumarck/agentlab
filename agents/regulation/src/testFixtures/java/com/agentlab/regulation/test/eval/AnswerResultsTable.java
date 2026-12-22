package com.agentlab.regulation.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.MarkdownTable;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToLongFunction;

@NoArgsConstructor(access = PRIVATE)
final class AnswerResultsTable {

  private static final String NONE = "-";
  private static final int KEY_CELLS = 2;
  private static final int CASE_KEY_CELLS = 3;
  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Model",
              "Variant",
              "All questions",
              "Deciding questions",
              "Questions that used the graph",
              "Groundedness (uncalibrated)",
              "Answered by the fallback",
              "Cost per question (USD, without the judge)",
              "Spent in all (USD)",
              "Model calls, median",
              "Tokens, median",
              "Tokens, highest",
              "Time, median",
              "Run"));
  private static final MarkdownTable CASES =
      new MarkdownTable(
          List.of(
              "Model",
              "Variant",
              "Question",
              "Kind",
              "Deciding",
              "Passed",
              "Fallback",
              "Cost (USD, without the judge)",
              "Model calls",
              "Tokens",
              "Time",
              "Why it failed"));

  static String summaryHeader() {
    return TABLE.header();
  }

  static void write(
      Path file,
      EvalReport report,
      AnswerKey key,
      Map<String, Integer> calls,
      BigDecimal spent,
      LocalDate day) {
    TABLE.write(file, cells(report, key, calls, spent, day), KEY_CELLS);
    report
        .results()
        .forEach(
            result -> CASES.write(file, caseCells(report, key, calls, result), CASE_KEY_CELLS));
  }

  private static List<String> cells(
      EvalReport report,
      AnswerKey key,
      Map<String, Integer> calls,
      BigDecimal spent,
      LocalDate day) {
    var results = report.results();
    return List.of(
        report.model(),
        report.loop(),
        passes(results),
        passes(results.stream().filter(result -> key.of(result.evalCase()).decides()).toList()),
        String.valueOf(results.stream().filter(result -> usedTheGraph(report, result)).count()),
        report.groundedness().map(Objects::toString).orElse(NONE),
        String.valueOf(results.stream().filter(AnswerResultsTable::byFallback).count()),
        dollars(
            results.stream()
                .map(result -> result.run().cost())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP)),
        dollars(spent),
        String.valueOf(median(results, result -> calls.get(result.evalCase().id()))),
        String.valueOf(median(results, AnswerResultsTable::tokens)),
        String.valueOf(results.stream().mapToLong(AnswerResultsTable::tokens).max().orElse(0)),
        seconds(median(results, AnswerResultsTable::millis)),
        day.toString());
  }

  private static List<String> caseCells(
      EvalReport report, AnswerKey key, Map<String, Integer> calls, CaseResult result) {
    var keyed = key.of(result.evalCase());
    return List.of(
        report.model(),
        report.loop(),
        result.evalCase().id(),
        Objects.requireNonNull(keyed.kind()).name().toLowerCase(Locale.ROOT).replace('_', '-'),
        yesOrNo(keyed.decides()),
        yesOrNo(result.passed()),
        yesOrNo(byFallback(result)),
        dollars(result.run().cost()),
        String.valueOf(calls.get(result.evalCase().id())),
        String.valueOf(tokens(result)),
        seconds(millis(result)),
        result.passed() ? NONE : String.join("; ", result.failures()).replace('|', '/'));
  }

  private static boolean usedTheGraph(EvalReport report, CaseResult result) {
    var variant = EvalVariant.of(report.loop());
    return result.run().toolCalls().stream()
        .anyMatch(call -> variant.asksTheGraphWith(call.tool()));
  }

  private static boolean byFallback(CaseResult result) {
    var modelSwitch = result.modelSwitch();
    return modelSwitch != null && modelSwitch.status() != Status.RERUN;
  }

  private static String passes(List<CaseResult> results) {
    var passed = results.stream().filter(CaseResult::passed).count();
    return results.isEmpty()
        ? NONE
        : "%d/%d (%d%%)"
            .formatted(passed, results.size(), Math.round(100.0 * passed / results.size()));
  }

  private static long median(List<CaseResult> results, ToLongFunction<CaseResult> value) {
    var sorted = results.stream().mapToLong(value).sorted().toArray();
    var upper = sorted.length / 2;
    return sorted.length % 2 == 1 ? sorted[upper] : (sorted[upper - 1] + sorted[upper]) / 2;
  }

  private static long tokens(CaseResult result) {
    var usage = result.run().usage();
    return usage.input() + usage.output() + usage.cacheRead() + usage.cacheWrite();
  }

  private static long millis(CaseResult result) {
    return result.run().latency().toMillis();
  }

  private static String dollars(BigDecimal amount) {
    return amount.setScale(4, RoundingMode.HALF_UP).toPlainString();
  }

  private static String seconds(long millis) {
    return String.format(Locale.ROOT, "%.1f s", millis / 1000.0);
  }

  private static String yesOrNo(boolean value) {
    return value ? "yes" : "no";
  }
}
