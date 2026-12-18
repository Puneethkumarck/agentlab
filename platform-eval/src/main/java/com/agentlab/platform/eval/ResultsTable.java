package com.agentlab.platform.eval;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ResultsTable {

  public static final String HEADER =
      "| Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |";
  static final String SEPARATOR = "|---|---|---|---|---|---|---|---|";
  static final String NOT_JUDGED = "not judged";

  private ResultsTable() {}

  public static void write(Path file, EvalReport report, LocalDate day) {
    try {
      var lines =
          Files.exists(file) ? new ArrayList<>(Files.readAllLines(file)) : new ArrayList<String>();
      Files.writeString(file, String.join("\n", withRow(lines, report, day)) + "\n");
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write eval results to " + file, e);
    }
  }

  private static List<String> withRow(List<String> lines, EvalReport report, LocalDate day) {
    var row = row(report, day);
    var header = lines.indexOf(HEADER);
    if (header < 0) {
      lines.add(HEADER);
      lines.add(SEPARATOR);
      lines.add(row);
      return lines;
    }
    var key = "| %s | %s |".formatted(report.model(), report.loop());
    var end = header + 2;
    while (end < lines.size() && lines.get(end).startsWith("|")) {
      if (lines.get(end).startsWith(key)) {
        lines.set(end, row);
        return lines;
      }
      end++;
    }
    lines.add(end, row);
    return lines;
  }

  private static String row(EvalReport report, LocalDate day) {
    return String.format(
        Locale.ROOT,
        "| %s | %s | %d | %.1f%% | %s | %s | %.1f s | %s |",
        report.model(),
        report.loop(),
        report.results().size(),
        report.passRate() * 100,
        report
            .groundedness()
            .map(groundedness -> groundedness.passed() + "/" + groundedness.judged())
            .orElse(NOT_JUDGED),
        report.meanCost().setScale(4, RoundingMode.HALF_UP).toPlainString(),
        report.p95Latency().toMillis() / 1000.0,
        day);
  }
}
