package com.agentlab.newsdesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.MarkdownTable;
import com.agentlab.platform.run.TokenUsage;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.ToLongFunction;

@NoArgsConstructor(access = PRIVATE)
public final class DigestResultsTable {

  public static final String EDITOR_PASS = "editor-pass";
  public static final String REWRITES = "rewrites";

  private static final String NONE = "-";
  private static final int KEY_CELLS = 2;
  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Variant",
              "Model",
              "Passes",
              "Precision",
              "Recall",
              "Category accuracy",
              "Groundedness (uncalibrated)",
              "Cost per digest (USD)",
              "Median latency",
              "Slowest",
              "Cache read tokens",
              "Cache write tokens",
              "Editor pass rate",
              "Rewrites per run",
              "Complete",
              "Run"));

  private static final int DAY_KEY_CELLS = 3;
  private static final MarkdownTable DAYS =
      new MarkdownTable(
          List.of("Variant", "Model", "Day", "Passed", "Precision", "Recall", "Category accuracy"));

  public static void write(Path file, EvalReport report, LocalDate day) {
    TABLE.write(file, cells(report, day), KEY_CELLS);
    report.results().forEach(result -> DAYS.write(file, dayCells(report, result), DAY_KEY_CELLS));
  }

  private static List<String> dayCells(EvalReport report, CaseResult result) {
    var one = List.of(result);
    return List.of(
        report.loop(),
        report.model(),
        result.evalCase().question(),
        result.passed() ? "yes" : "no",
        mean(one, SelectionGrader.PRECISION),
        mean(one, SelectionGrader.RECALL),
        mean(one, CategoryGrader.ACCURACY));
  }

  private static List<String> cells(EvalReport report, LocalDate day) {
    var results = report.results();
    if (results.isEmpty()) {
      throw new IllegalArgumentException("An eval run of no days has no row");
    }
    return List.of(
        report.loop(),
        report.model(),
        results.stream().filter(CaseResult::passed).count() + "/" + results.size(),
        mean(results, SelectionGrader.PRECISION),
        mean(results, SelectionGrader.RECALL),
        mean(results, CategoryGrader.ACCURACY),
        report.groundedness().map(Objects::toString).orElse(NONE),
        costPerDigest(results),
        seconds(median(results)),
        seconds(latencies(results).getLast()),
        perDigest(results, TokenUsage::cacheRead),
        perDigest(results, TokenUsage::cacheWrite),
        mean(results, EDITOR_PASS),
        mean(results, REWRITES),
        complete(results),
        day.toString());
  }

  private static String mean(List<CaseResult> results, String metric) {
    var average =
        results.stream()
            .map(result -> result.metrics().get(metric))
            .filter(Objects::nonNull)
            .mapToDouble(Double::doubleValue)
            .average();
    return average.isPresent() ? String.format(Locale.ROOT, "%.2f", average.getAsDouble()) : NONE;
  }

  private static String costPerDigest(List<CaseResult> results) {
    return results.stream()
        .map(result -> result.run().cost())
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .divide(BigDecimal.valueOf(results.size()), 4, RoundingMode.HALF_UP)
        .toPlainString();
  }

  private static String perDigest(List<CaseResult> results, ToLongFunction<TokenUsage> tokens) {
    var total = results.stream().map(result -> result.run().usage()).mapToLong(tokens).sum();
    return String.valueOf(Math.round((double) total / results.size()));
  }

  private static List<Duration> latencies(List<CaseResult> results) {
    return results.stream().map(result -> result.run().latency()).sorted().toList();
  }

  private static Duration median(List<CaseResult> results) {
    var latencies = latencies(results);
    var upper = latencies.size() / 2;
    return latencies.size() % 2 == 1
        ? latencies.get(upper)
        : latencies.get(upper - 1).plus(latencies.get(upper)).dividedBy(2);
  }

  private static String seconds(Duration latency) {
    return String.format(Locale.ROOT, "%.1f s", latency.toMillis() / 1000.0);
  }

  private static String complete(List<CaseResult> results) {
    var onFallback =
        results.stream()
            .filter(DigestResultsTable::stayedOnFallback)
            .map(result -> result.evalCase().question())
            .toList();
    return onFallback.isEmpty() ? "yes" : "no: " + String.join(", ", onFallback);
  }

  private static boolean stayedOnFallback(CaseResult result) {
    var modelSwitch = result.modelSwitch();
    return modelSwitch != null && modelSwitch.status() != Status.RERUN;
  }
}
