package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static java.util.stream.Collectors.toMap;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalReport;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

record VariantRuns(AnswerKey key, Map<EvalVariant, List<EvalReport>> reports) {

  static final int RUNS = 3;
  private static final int NEEDED = 2;

  VariantRuns only(QuestionSet set) {
    return new VariantRuns(
        key,
        reports.entrySet().stream()
            .collect(
                toMap(
                    Map.Entry::getKey,
                    ofVariant ->
                        ofVariant.getValue().stream()
                            .filter(report -> setOf(report) == set)
                            .toList())));
  }

  List<String> questions() {
    return cases().map(EvalCase::id).toList();
  }

  List<String> deciding() {
    return cases().filter(evalCase -> key.of(evalCase).decides()).map(EvalCase::id).toList();
  }

  List<EvalReport> of(EvalVariant variant) {
    return reports.getOrDefault(variant, List.of());
  }

  List<CaseResult> resultsOf(EvalVariant variant) {
    return of(variant).stream().flatMap(report -> report.results().stream()).toList();
  }

  long passes(EvalVariant variant, String question) {
    return resultsOf(variant).stream()
        .filter(result -> result.evalCase().id().equals(question))
        .filter(CaseResult::passed)
        .count();
  }

  boolean passed(EvalVariant variant, String question) {
    return passes(variant, question) >= NEEDED;
  }

  long passed(EvalVariant variant, List<String> questions) {
    return questions.stream().filter(question -> passed(variant, question)).count();
  }

  private Stream<EvalCase> cases() {
    return resultsOf(GRAPH).stream().map(CaseResult::evalCase).distinct();
  }

  private QuestionSet setOf(EvalReport report) {
    return QuestionSet.of(key.of(report.results().getFirst().evalCase()));
  }
}
