package com.agentlab.regulation.test.eval;

import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

enum QuestionSet {
  FIRST,
  HARDER;

  private static final Set<Kind> HARDER_KINDS =
      EnumSet.of(Kind.TWO_REFERENCES, Kind.DATE, Kind.NEAR_MISS);

  static QuestionSet of(KeyedQuestion question) {
    return HARDER_KINDS.contains(question.kind()) ? HARDER : FIRST;
  }

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT);
  }
}
