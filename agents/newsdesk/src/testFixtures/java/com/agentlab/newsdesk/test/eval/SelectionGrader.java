package com.agentlab.newsdesk.test.eval;

import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public final class SelectionGrader implements Grader {

  public static final String PRECISION = "selection-precision";
  public static final String RECALL = "selection-recall";

  private static final double BAR = 0.8;

  private final Map<String, LabelledDay> days;

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    var precision = metrics(evalCase, run).get(PRECISION);
    if (precision == null || precision >= BAR) {
      return Optional.empty();
    }
    var inScope = day(evalCase).inScope();
    var outOfScope =
        cited(run).stream()
            .filter(number -> !inScope.contains(number))
            .map(String::valueOf)
            .collect(joining(", "));
    return Optional.of(
        String.format(
            Locale.ROOT,
            "selection: precision %.2f is below %.2f, out of scope: items %s",
            precision,
            BAR,
            outOfScope));
  }

  @Override
  public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    var inScope = day(evalCase).inScope();
    var cited = cited(run);
    var right = (double) cited.stream().filter(inScope::contains).count();
    var metrics = new HashMap<String, Double>();
    if (!cited.isEmpty()) {
      metrics.put(PRECISION, right / cited.size());
    }
    if (!inScope.isEmpty()) {
      metrics.put(RECALL, right / inScope.size());
    }
    return metrics;
  }

  private LabelledDay day(EvalCase evalCase) {
    return Objects.requireNonNull(days.get(evalCase.question()));
  }

  private static List<Integer> cited(CaseRun run) {
    return run.citations().stream().distinct().toList();
  }
}
