package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

record OutsideActGrader(AnswerKey key) implements Grader {

  private static final String NOT_FOUND = "NOT_FOUND";
  private static final Pattern NUMBER = Pattern.compile("\\d+/\\d+");

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    var expected = key.of(evalCase).outsideAct();
    if (expected == null || !run.outcome().equals(NOT_FOUND)) {
      return Optional.empty();
    }
    var named = AnswerText.outsideAct(run.answer());
    return named.map(OutsideActGrader::numbers).filter(numbers(expected)::equals).isPresent()
        ? Optional.empty()
        : Optional.of("outside act: expected %s, got %s".formatted(expected, named.orElse("none")));
  }

  static boolean hasNumber(String act) {
    return !numbers(act).isEmpty();
  }

  private static Set<String> numbers(String act) {
    return NUMBER.matcher(act).results().map(MatchResult::group).collect(Collectors.toSet());
  }
}
