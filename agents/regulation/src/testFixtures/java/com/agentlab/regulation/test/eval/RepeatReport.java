package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.AnswerResultsTable.dollars;
import static com.agentlab.regulation.test.eval.AnswerResultsTable.median;
import static com.agentlab.regulation.test.eval.AnswerResultsTable.seconds;
import static com.agentlab.regulation.test.eval.AnswerResultsTable.share;
import static com.agentlab.regulation.test.eval.AnswerResultsTable.yesOrNo;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.SourceEvidence;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

record RepeatReport(
    AnswerKey key, List<MeasuredRun> before, List<MeasuredRun> after, String tokenLimit) {

  private static final String NONE = "-";
  private static final String NO_ACT = "none";

  String text() {
    return Stream.of(cost(), both(), sets(), notAlways(), unnamed(), added())
        .filter(section -> !section.isEmpty())
        .collect(joining("\n\n"));
  }

  private String cost() {
    var rows =
        after.stream()
            .map(run ->
                List.of(
                    run.name(),
                    run.day().toString(),
                    String.valueOf(run.report().results().size()),
                    dollars(run.spent())))
            .toList();
    var all = after.stream().map(MeasuredRun::spent).reduce(BigDecimal.ZERO, BigDecimal::add);
    return section(
            "What the later runs cost",
            List.of("Run", "Day", "Questions", "Cost (USD, with the judge)"),
            rows)
        + "\n\nIn all %s USD.".formatted(dollars(all));
  }

  private String both() {
    var again = questions().stream().filter(question -> !results(before, question).isEmpty());
    var ids = again.map(EvalCase::id).toList();
    if (ids.isEmpty()) {
      return "";
    }
    return section(
        "The questions asked before and now",
        List.of("Measure", "Before", "Now"),
        List.of(
            measure("Questions passed", this::passed),
            measure(
                "Cost per question (USD, without the judge)",
                runs -> averageCost(ofQuestions(runs, ids))),
            measure(
                "Tokens, median",
                runs -> String.valueOf(median(ofQuestions(runs, ids), AnswerResultsTable::tokens))),
            measure("Tokens, highest", runs -> highestTokens(ofQuestions(runs, ids))),
            measure(
                "Time, median",
                runs -> seconds(median(ofQuestions(runs, ids), AnswerResultsTable::millis)))));
  }

  private String sets() {
    var rows =
        Stream.of(QuestionSet.values())
            .map(set -> questions().stream().filter(asked -> setOf(asked) == set).toList())
            .filter(asked -> !asked.isEmpty())
            .map(asked -> {
              var deciding = asked.stream().filter(one -> key.of(one).decides()).toList();
              return List.of(
                  setOf(asked.getFirst()).toString(),
                  String.valueOf(asked.size()),
                  passes(before, asked),
                  passes(after, asked),
                  String.valueOf(deciding.size()),
                  passes(before, deciding),
                  passes(after, deciding));
            })
            .toList();
    return section(
        "Questions passed",
        List.of(
            "Set",
            "Questions",
            "Passed before",
            "Passed now",
            "Deciding questions",
            "Passed before",
            "Passed now"),
        rows);
  }

  private String notAlways() {
    var rows =
        questions().stream()
            .filter(question -> !always(before, question) || !always(after, question))
            .map(question ->
                List.of(
                    question.id(),
                    setOf(question).toString(),
                    yesOrNo(key.of(question).decides()),
                    passesOf(before, question),
                    passesOf(after, question),
                    reasons(results(before, question)),
                    reasons(results(after, question))))
            .toList();
    return rows.isEmpty()
        ? "## Questions that did not pass each time\n\nEvery question passed each time."
        : section(
            "Questions that did not pass each time",
            List.of(
                "Question",
                "Set",
                "Deciding",
                "Before",
                "Now",
                "Why it failed before",
                "Why it failed now"),
            rows);
  }

  private String unnamed() {
    var rows =
        questions().stream()
            .filter(question -> !NamedJurisdiction.in(question.question()))
            .map(question ->
                List.of(
                    question.id(),
                    passesOf(before, question),
                    passesOf(after, question),
                    highestTokens(results(before, question)),
                    highestTokens(results(after, question)),
                    results(before, question).isEmpty() ? NONE : acts(results(before, question)),
                    acts(results(after, question)),
                    NamedJurisdiction.term(question.question()).orElse(NONE)))
            .toList();
    return rows.isEmpty()
        ? ""
        : section(
            "Questions that name no jurisdiction",
            "They hold no name of a country, a union, an authority or an act. A legal term that"
                + " only one jurisdiction has still points to it. A run may use %s tokens."
                    .formatted(tokenLimit),
            List.of(
                "Question",
                "Passed before",
                "Passed now",
                "Tokens before, highest",
                "Tokens now, highest",
                "Acts cited before, in each result",
                "Acts cited now, in each result",
                "Term of one jurisdiction"),
            rows);
  }

  private String added() {
    var rows =
        questions().stream()
            .filter(question -> results(before, question).isEmpty())
            .map(question -> {
              var results = results(after, question);
              return List.of(
                  question.id(),
                  Objects.requireNonNull(key.of(question).kind())
                      .name()
                      .toLowerCase(Locale.ROOT)
                      .replace('_', '-'),
                  yesOrNo(key.of(question).decides()),
                  passesOf(after, question),
                  acts(results),
                  averageCost(results),
                  highestTokens(results),
                  reasons(results));
            })
            .toList();
    return rows.isEmpty()
        ? ""
        : section(
            "Questions that were not asked before",
            List.of(
                "Question",
                "Kind",
                "Deciding",
                "Passed",
                "Acts cited, in each result",
                "Cost (USD, without the judge)",
                "Tokens, highest",
                "Why it failed"),
            rows);
  }

  private List<String> measure(String name, Function<List<MeasuredRun>, String> value) {
    return List.of(name, value.apply(before), value.apply(after));
  }

  private String passed(List<MeasuredRun> runs) {
    var again =
        questions().stream().filter(question -> !results(before, question).isEmpty()).toList();
    return share(again.stream().filter(question -> passed(runs, question)).count(), again.size());
  }

  private static String passes(List<MeasuredRun> runs, List<EvalCase> questions) {
    var asked = questions.stream().filter(question -> !results(runs, question).isEmpty()).toList();
    if (asked.isEmpty()) {
      return NONE;
    }
    var passed = asked.stream().filter(question -> passed(runs, question)).count();
    return asked.size() < questions.size()
        ? "%d of %d".formatted(passed, asked.size())
        : String.valueOf(passed);
  }

  private static boolean passed(List<MeasuredRun> runs, EvalCase question) {
    var results = results(runs, question);
    return 2 * results.stream().filter(CaseResult::passed).count() > results.size();
  }

  private static boolean always(List<MeasuredRun> runs, EvalCase question) {
    return results(runs, question).stream().allMatch(CaseResult::passed);
  }

  private static String passesOf(List<MeasuredRun> runs, EvalCase question) {
    var results = results(runs, question);
    return results.isEmpty()
        ? NONE
        : "%d/%d".formatted(results.stream().filter(CaseResult::passed).count(), results.size());
  }

  private static String acts(List<CaseResult> results) {
    return results.stream().map(RepeatReport::acts).collect(joining("; "));
  }

  private static String acts(CaseResult result) {
    var acts =
        result.run().sources().stream()
            .map(SourceEvidence::source)
            .map(address -> address.substring(0, address.indexOf(':')))
            .distinct()
            .sorted()
            .collect(joining(", "));
    return acts.isEmpty() ? NO_ACT : acts;
  }

  private static String reasons(List<CaseResult> results) {
    var reasons =
        results.stream()
            .flatMap(result -> result.failures().stream())
            .distinct()
            .collect(joining("; "))
            .replace('|', '/')
            .replaceAll("\\R", " ");
    return reasons.isEmpty() ? NONE : reasons;
  }

  private static String averageCost(List<CaseResult> results) {
    return dollars(
        results.stream()
            .map(result -> result.run().cost())
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(results.size()), 6, RoundingMode.HALF_UP));
  }

  private static String highestTokens(List<CaseResult> results) {
    return results.isEmpty()
        ? NONE
        : String.valueOf(
            results.stream().mapToLong(AnswerResultsTable::tokens).max().orElseThrow());
  }

  private List<EvalCase> questions() {
    return after.stream()
        .flatMap(run -> run.report().results().stream())
        .map(CaseResult::evalCase)
        .distinct()
        .toList();
  }

  private QuestionSet setOf(EvalCase question) {
    return QuestionSet.of(key.of(question));
  }

  private static List<CaseResult> ofQuestions(List<MeasuredRun> runs, List<String> ids) {
    return runs.stream()
        .flatMap(run -> run.report().results().stream())
        .filter(result -> ids.contains(result.evalCase().id()))
        .toList();
  }

  private static List<CaseResult> results(List<MeasuredRun> runs, EvalCase question) {
    return ofQuestions(runs, List.of(question.id()));
  }

  private static String section(String title, List<String> columns, List<List<String>> rows) {
    return "## %s\n\n%s".formatted(title, table(columns, rows));
  }

  private static String section(
      String title, String note, List<String> columns, List<List<String>> rows) {
    return "## %s\n\n%s\n\n%s".formatted(title, note, table(columns, rows));
  }

  private static String table(List<String> columns, List<List<String>> rows) {
    var lines =
        Stream.of(
            Stream.of(line(columns), "|" + "---|".repeat(columns.size())),
            rows.stream().map(RepeatReport::line));
    return lines.flatMap(Function.identity()).collect(joining("\n"));
  }

  private static String line(List<String> cells) {
    return "| " + String.join(" | ", cells) + " |";
  }
}
