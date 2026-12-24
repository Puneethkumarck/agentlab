package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public enum QuestionSet {
  @JsonProperty("first")
  FIRST("first"),
  @JsonProperty("harder")
  HARDER("harder"),
  @JsonProperty("japan")
  JAPAN("Japan");

  private static final Set<Kind> HARDER_KINDS =
      EnumSet.of(Kind.TWO_REFERENCES, Kind.DATE, Kind.NEAR_MISS);

  private final String title;

  QuestionSet(String title) {
    this.title = title;
  }

  static Map<QuestionSet, List<EvalCase>> split(EvalDataset dataset, AnswerKey key) {
    return dataset.cases().stream().collect(groupingBy(evalCase -> of(key.of(evalCase))));
  }

  public static QuestionSet of(KeyedQuestion question) {
    if (question.set() != null) {
      return question.set();
    }
    return HARDER_KINDS.contains(question.kind()) ? HARDER : FIRST;
  }

  static String titles(Collection<QuestionSet> sets) {
    return sets.stream().sorted().map(QuestionSet::toString).collect(joining(" and "));
  }

  @Override
  public String toString() {
    return title;
  }
}
