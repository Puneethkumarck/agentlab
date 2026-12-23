package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.groupingBy;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

enum QuestionSet {
  FIRST,
  HARDER;

  private static final Set<Kind> HARDER_KINDS =
      EnumSet.of(Kind.TWO_REFERENCES, Kind.DATE, Kind.NEAR_MISS);

  static Map<QuestionSet, List<EvalCase>> split(EvalDataset dataset, AnswerKey key) {
    return dataset.cases().stream().collect(groupingBy(evalCase -> of(key.of(evalCase))));
  }

  static QuestionSet of(KeyedQuestion question) {
    return HARDER_KINDS.contains(question.kind()) ? HARDER : FIRST;
  }

  QuestionSet other() {
    return this == FIRST ? HARDER : FIRST;
  }

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT);
  }
}
