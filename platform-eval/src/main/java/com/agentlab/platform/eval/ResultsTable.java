package com.agentlab.platform.eval;

import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public final class ResultsTable {

  static final String NOT_JUDGED = "not judged";

  private static final int KEY_CELLS = 2;
  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Model",
              "Loop",
              "Cases",
              "Pass rate",
              "Groundedness",
              "Cost per task (USD)",
              "p95 latency",
              "Run"));

  public static final String HEADER = TABLE.header();
  static final String SEPARATOR = TABLE.separator();

  private ResultsTable() {}

  public static void write(Path file, EvalReport report, LocalDate day) {
    TABLE.write(file, cells(report, day), KEY_CELLS);
  }

  private static List<String> cells(EvalReport report, LocalDate day) {
    return List.of(
        report.model(),
        report.loop(),
        String.valueOf(report.results().size()),
        String.format(Locale.ROOT, "%.1f%%", report.passRate() * 100),
        report.groundedness().map(EvalReport.Groundedness::toString).orElse(NOT_JUDGED),
        report.meanCost().setScale(4, RoundingMode.HALF_UP).toPlainString(),
        String.format(Locale.ROOT, "%.1f s", report.p95Latency().toMillis() / 1000.0),
        day.toString());
  }
}
