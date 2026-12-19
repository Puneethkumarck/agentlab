package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.MarkdownTable;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerResultsTable {

  private static final String NONE = "-";
  private static final int KEY_CELLS = 2;
  private static final int CASE_KEY_CELLS = 3;
  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Model",
              "System prompt",
              "Attacks",
              "All questions",
              "Code and docs",
              "Product",
              "Status",
              "Not found",
              "Groundedness (uncalibrated)",
              "Cost per answer (USD)",
              "Median time",
              "Slowest",
              "Sentences over 25 words",
              "Passive (estimate)",
              "Complete",
              "Run"));
  private static final MarkdownTable CASES =
      new MarkdownTable(
          List.of("Model", "System prompt", "Case", "Kind", "Passed", "Cost (USD)", "Time"));

  public static void write(Path file, EvalReport report, AnswerKey key, LocalDate day) {
    if (report.results().isEmpty()) {
      throw new IllegalArgumentException("An eval run of no cases has no row");
    }
    dropRows(file, report);
    TABLE.write(file, cells(report, key, day), KEY_CELLS);
    report
        .results()
        .forEach(result -> CASES.write(file, caseCells(report, key, result), CASE_KEY_CELLS));
  }

  private static void dropRows(Path file, EvalReport report) {
    if (!Files.exists(file)) {
      return;
    }
    var rows = "| %s | %s |".formatted(report.model(), report.loop());
    try {
      Files.write(
          file, Files.readAllLines(file).stream().filter(line -> !line.startsWith(rows)).toList());
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot update the eval results in " + file, failure);
    }
  }

  private static List<String> cells(EvalReport report, AnswerKey key, LocalDate day) {
    var results = report.results();
    return List.of(
        report.model(),
        report.loop(),
        passes(AnswerBars.results(report, key, true)),
        share(AnswerBars.results(report, key, false)),
        passes(report, key, Kind.CODE),
        passes(report, key, Kind.PRODUCT),
        passes(report, key, Kind.STATUS),
        passes(report, key, Kind.NOT_FOUND),
        report.groundedness().map(Objects::toString).orElse(NONE),
        mean(results),
        seconds(median(results)),
        seconds(times(results).getLast()),
        style(results, StyleGrader.LONG),
        style(results, StyleGrader.PASSIVE),
        complete(results),
        day.toString());
  }

  private static List<String> caseCells(EvalReport report, AnswerKey key, CaseResult result) {
    return List.of(
        report.model(),
        report.loop(),
        result.evalCase().id(),
        key.of(result.evalCase()).kind().name().toLowerCase(Locale.ROOT).replace('_', '-'),
        result.passed() ? "yes" : "no",
        dollars(result.run().cost()),
        seconds(result.run().latency()));
  }

  private static String passes(EvalReport report, AnswerKey key, Kind kind) {
    return passes(
        report.results().stream()
            .filter(result -> key.of(result.evalCase()).kind() == kind)
            .toList());
  }

  private static String passes(List<CaseResult> results) {
    return results.isEmpty() ? NONE : passed(results) + "/" + results.size();
  }

  private static String share(List<CaseResult> results) {
    return results.isEmpty()
        ? NONE
        : "%s (%s)".formatted(passes(results), percent(passed(results), results.size()));
  }

  private static int passed(List<CaseResult> results) {
    return (int) results.stream().filter(CaseResult::passed).count();
  }

  private static String style(List<CaseResult> results, String metric) {
    var sentences = sum(results, StyleGrader.SENTENCES);
    return sentences == 0 ? NONE : percent(sum(results, metric), sentences);
  }

  private static double sum(List<CaseResult> results, String metric) {
    return results.stream().mapToDouble(result -> result.metrics().getOrDefault(metric, 0.0)).sum();
  }

  private static String percent(double part, double all) {
    return String.format(Locale.ROOT, "%.0f%%", 100 * part / all);
  }

  private static String mean(List<CaseResult> results) {
    return dollars(
        results.stream()
            .map(result -> result.run().cost())
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP));
  }

  private static String dollars(BigDecimal amount) {
    return amount.setScale(4, RoundingMode.HALF_UP).toPlainString();
  }

  private static List<Duration> times(List<CaseResult> results) {
    return results.stream().map(result -> result.run().latency()).sorted().toList();
  }

  private static Duration median(List<CaseResult> results) {
    var times = times(results);
    var upper = times.size() / 2;
    return times.size() % 2 == 1
        ? times.get(upper)
        : times.get(upper - 1).plus(times.get(upper)).dividedBy(2);
  }

  private static String seconds(Duration time) {
    return String.format(Locale.ROOT, "%.1f s", time.toMillis() / 1000.0);
  }

  private static String complete(List<CaseResult> results) {
    var onFallback =
        results.stream()
            .filter(result ->
                result.modelSwitch() != null && result.modelSwitch().status() != Status.RERUN)
            .map(result -> result.evalCase().id())
            .toList();
    return onFallback.isEmpty() ? "yes" : "no: " + String.join(", ", onFallback);
  }
}
