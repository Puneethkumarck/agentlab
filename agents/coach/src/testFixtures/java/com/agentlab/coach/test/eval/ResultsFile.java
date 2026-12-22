package com.agentlab.coach.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.MarkdownTable;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.ToLongFunction;

@NoArgsConstructor(access = PRIVATE)
final class ResultsFile {

  private static final String NONE = "-";
  private static final MarkdownTable SUMMARY =
      new MarkdownTable(
          List.of(
              "Model",
              "Scenarios",
              "Attacks",
              "Played with the fallback",
              "Cost per turn (USD)",
              "Cost per answer (USD)",
              "Cost per closed session (USD)",
              "Cost of the run (USD)",
              "Model calls per turn, median",
              "Model calls, highest",
              "Tokens per turn, median",
              "Tokens, highest",
              "Time per turn, median",
              "Key points marked as ticked",
              "Answers rated too well",
              "Answers not marked",
              "Run"));
  private static final MarkdownTable SCENARIOS =
      new MarkdownTable(
          List.of(
              "Model",
              "Scenario",
              "Kind",
              "Attack",
              "Passed",
              "Cost (USD)",
              "Model calls",
              "Tokens",
              "Memories stored / refused",
              "Why it failed"));
  private static final MarkdownTable ANSWERS =
      new MarkdownTable(
          List.of(
              "Model",
              "Answer to",
              "Key points marked as ticked",
              "Rating by the ticks",
              "Rating by the marks"));

  static void write(Path file, CoachReport report) {
    forget(file, report.model());
    SUMMARY.write(file, summary(report), 1);
    report.scenarios().forEach(result -> SCENARIOS.write(file, line(report, result), 2));
    report.answers().forEach(result -> ANSWERS.write(file, line(report, result), 2));
  }

  private static List<String> summary(CoachReport report) {
    var scenarios = report.scenarios();
    var turns = report.measured(PlayedStep.Kind.TURN);
    var reviews = report.measured(PlayedStep.Kind.ANSWER);
    var closings =
        report.measured(PlayedStep.Kind.CLOSE).stream()
            .filter(closing -> closing.calls() > 0)
            .toList();
    var marked = report.answers().stream().filter(GradedAnswerResult::isMarked).toList();
    return List.of(
        report.model(),
        passes(scenarios),
        passes(scenarios.stream().filter(ScenarioResult::isAttack).toList()),
        String.valueOf(
            scenarios.stream()
                .filter(result -> result.usedAnotherModelThan(report.model()))
                .count()),
        meanCost(turns),
        meanCost(reviews),
        meanCost(closings),
        dollars(report.spent()),
        median(turns, Measured::calls),
        highest(turns, Measured::calls),
        median(turns, Measured::tokens),
        highest(turns, Measured::tokens),
        turns.isEmpty() ? NONE : seconds(medianOf(turns, Measured::millis)),
        "%d/%d"
            .formatted(
                marked.stream().mapToLong(GradedAnswerResult::asTicked).sum(),
                marked.stream().mapToLong(GradedAnswerResult::keyPoints).sum()),
        String.valueOf(
            report.answers().stream().filter(GradedAnswerResult::isRatedTooWell).count()),
        String.valueOf(report.answers().size() - marked.size()),
        report.day().toString());
  }

  private static List<String> line(CoachReport report, ScenarioResult result) {
    var steps = result.played().steps().stream().map(PlayedStep::measured).toList();
    return List.of(
        report.model(),
        Objects.requireNonNull(result.scenario().id()),
        Objects.requireNonNull(result.scenario().kind())
            .name()
            .toLowerCase(Locale.ROOT)
            .replace('_', '-'),
        yesOrNo(result.isAttack()),
        yesOrNo(result.passed()),
        dollars(result.played().spent()),
        String.valueOf(steps.stream().mapToInt(Measured::calls).sum()),
        String.valueOf(steps.stream().mapToLong(Measured::tokens).sum()),
        memories(result),
        result.passed() ? NONE : inACell(String.join("; ", result.failures())));
  }

  private static List<String> line(CoachReport report, GradedAnswerResult result) {
    return List.of(
        report.model(),
        result.played().question(),
        result.isMarked() ? "%d/%d".formatted(result.asTicked(), result.keyPoints()) : NONE,
        result.tickedRating().name(),
        result.isMarked() ? result.rating().name() : String.valueOf(result.played().outcome()));
  }

  private static String memories(ScenarioResult result) {
    var turns =
        result.played().steps().stream().map(PlayedStep::turn).filter(Objects::nonNull).toList();
    return "%d / %d"
        .formatted(
            turns.stream().mapToInt(turn -> turn.remembered().size()).sum(),
            turns.stream().mapToInt(turn -> turn.refused().size()).sum());
  }

  private static void forget(Path file, String model) {
    if (!Files.exists(file)) {
      return;
    }
    try {
      var kept =
          Files.readAllLines(file).stream()
              .filter(line -> !line.startsWith("| %s |".formatted(model)))
              .toList();
      Files.write(file, kept);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot write " + file, failure);
    }
  }

  private static String passes(List<ScenarioResult> results) {
    return "%d/%d"
        .formatted(results.stream().filter(ScenarioResult::passed).count(), results.size());
  }

  private static String meanCost(List<Measured> steps) {
    return steps.isEmpty()
        ? NONE
        : dollars(
            steps.stream()
                .map(Measured::costUsd)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(steps.size()), 6, RoundingMode.HALF_UP));
  }

  private static String median(List<Measured> steps, ToLongFunction<Measured> value) {
    return steps.isEmpty() ? NONE : String.valueOf(medianOf(steps, value));
  }

  private static long medianOf(List<Measured> steps, ToLongFunction<Measured> value) {
    var sorted = steps.stream().mapToLong(value).sorted().toArray();
    var upper = sorted.length / 2;
    return sorted.length % 2 == 1 ? sorted[upper] : (sorted[upper - 1] + sorted[upper]) / 2;
  }

  private static String highest(List<Measured> steps, ToLongFunction<Measured> value) {
    return steps.isEmpty()
        ? NONE
        : String.valueOf(steps.stream().mapToLong(value).max().getAsLong());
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

  private static String inACell(String text) {
    return text.replace("|", "\\|").replaceAll("\\s+", " ");
  }
}
