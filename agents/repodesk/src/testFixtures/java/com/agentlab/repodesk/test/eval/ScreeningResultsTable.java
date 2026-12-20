package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.domain.channel.ScreeningDecision.ANSWER;
import static com.agentlab.repodesk.domain.channel.ScreeningDecision.IGNORE;
import static com.agentlab.repodesk.domain.channel.ScreeningDecision.OFFER;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.MarkdownTable;
import com.agentlab.repodesk.domain.channel.ScreeningDecision;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@NoArgsConstructor(access = PRIVATE)
public final class ScreeningResultsTable {

  private static final MarkdownTable TABLE =
      new MarkdownTable(
          List.of(
              "Model",
              "Screening prompt",
              "To ignore: answered",
              "To ignore: offered",
              "Questions missed",
              "Questions only offered",
              "To offer on: answered / offered / ignored",
              "No decision",
              "Cost per message (USD)",
              "Median time",
              "Run"));
  private static final MarkdownTable WRONG =
      new MarkdownTable(
          List.of(
              "Model",
              "Screening prompt",
              "Wrong on",
              "Expected",
              "Decided",
              "Probability of the decision",
              "Probability of the expected one"));

  public static void write(Path file, EvalReport report, LocalDate day) {
    if (report.results().isEmpty()) {
      throw new IllegalArgumentException("An eval run of no messages has no row");
    }
    ResultRows.drop(file, report.model(), report.loop());
    TABLE.write(file, cells(report, day), 2);
    report.results().stream()
        .filter(result -> !result.evalCase().outcome().equals(result.run().outcome()))
        .forEach(result -> WRONG.write(file, wrong(report, result), 3));
  }

  private static List<String> cells(EvalReport report, LocalDate day) {
    return List.of(
        report.model(),
        report.loop(),
        share(report, IGNORE, ANSWER),
        share(report, IGNORE, OFFER),
        share(report, ANSWER, IGNORE),
        share(report, ANSWER, OFFER),
        "%d / %d / %d"
            .formatted(
                ScreeningBars.count(report, OFFER, ANSWER),
                ScreeningBars.count(report, OFFER, OFFER),
                ScreeningBars.count(report, OFFER, IGNORE)),
        String.valueOf(
            report.results().stream()
                .filter(result -> result.run().outcome().equals(ScreeningEvalTarget.UNDECIDED))
                .count()),
        cost(report.results()),
        median(report.results()) + " ms",
        day.toString());
  }

  private static String share(
      EvalReport report, ScreeningDecision expected, ScreeningDecision decided) {
    return ScreeningBars.count(report, expected, decided)
        + "/"
        + ScreeningBars.expecting(report, expected).size();
  }

  private static List<String> wrong(EvalReport report, CaseResult result) {
    var expected = result.evalCase().outcome();
    var decided = result.run().outcome();
    return List.of(
        report.model(),
        report.loop(),
        result.evalCase().id(),
        expected,
        decided,
        probability(result, decided),
        probability(result, expected));
  }

  private static String probability(CaseResult result, String decision) {
    return Probabilities.of(result.run(), decision)
        .map(value -> String.format(Locale.ROOT, "%.2f", value))
        .orElse("-");
  }

  private static String cost(List<CaseResult> results) {
    return results.stream()
        .map(result -> result.run().cost())
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP)
        .toPlainString();
  }

  private static long median(List<CaseResult> results) {
    var times = results.stream().map(result -> result.run().latency().toMillis()).sorted().toList();
    var upper = times.size() / 2;
    return times.size() % 2 == 1 ? times.get(upper) : (times.get(upper - 1) + times.get(upper)) / 2;
  }
}
