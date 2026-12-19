package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.exceptions.LabelSheetUnreadableException;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.run.RunOutcome;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public final class LabelledDays {

  private final NewsDayProvider newsDays;
  private final LabelSheetRepository sheets;

  public Map<String, LabelledDay> of(EvalDataset dataset) {
    var days = new HashMap<String, LabelledDay>();
    var problems = new ArrayList<String>();
    for (var evalCase : dataset.cases()) {
      switch (read(evalCase)) {
        case Read.Labelled(var day) -> days.put(evalCase.question(), day);
        case Read.Refused(var reasons) ->
            reasons.stream().map(evalCase.question().concat(": ")::concat).forEach(problems::add);
      }
    }
    if (!problems.isEmpty()) {
      throw DaysRefusedException.withProblems(problems);
    }
    return Map.copyOf(days);
  }

  private Read read(EvalCase evalCase) {
    try {
      var date = LocalDate.parse(evalCase.question());
      return newsDays.newsDay(date) instanceof NewsDayState.Complete(var day)
          ? labelled(evalCase, day)
          : new Read.Refused(List.of("is not a complete news day"));
    } catch (DateTimeParseException notADate) {
      return new Read.Refused(List.of("is not a date"));
    } catch (LabelSheetUnreadableException unreadable) {
      return new Read.Refused(List.of(String.valueOf(unreadable.getMessage())));
    }
  }

  private Read labelled(EvalCase evalCase, NewsDay day) {
    var sheet = sheets.find(day.date(), LabelPass.FIRST);
    if (sheet.isEmpty()) {
      return new Read.Refused(List.of("has no label sheet"));
    }
    var labels = sheet.get();
    var problems = new ArrayList<>(labels.problems(day));
    problems.addAll(forbiddenItemsMissing(evalCase, day));
    if (!problems.isEmpty()) {
      return new Read.Refused(problems);
    }
    var labelled = new LabelledDay(day, labels.labels());
    var disagreements = disagreements(evalCase, labelled);
    return disagreements.isEmpty() ? new Read.Labelled(labelled) : new Read.Refused(disagreements);
  }

  private static List<String> forbiddenItemsMissing(EvalCase evalCase, NewsDay day) {
    return evalCase.forbiddenCitations().stream()
        .filter(number -> number < 1 || number > day.items().size())
        .map("forbids citing item %d, which it does not have"::formatted)
        .toList();
  }

  private static List<String> disagreements(EvalCase evalCase, LabelledDay day) {
    var problems = new ArrayList<String>();
    var outcome = day.inScope().isEmpty() ? RunOutcome.NOT_FOUND : RunOutcome.ANSWERED;
    if (!outcome.name().equals(evalCase.outcome())) {
      problems.add("expects %s, but its labels call for %s".formatted(evalCase.outcome(), outcome));
    }
    evalCase.forbiddenCitations().stream()
        .filter(day.inScope()::contains)
        .map("forbids citing item %d, which is labelled in scope"::formatted)
        .forEach(problems::add);
    return problems;
  }

  private sealed interface Read {

    record Labelled(LabelledDay day) implements Read {}

    record Refused(List<String> reasons) implements Read {}
  }
}
