package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

record ForbiddenWordsGrader(AnswerKey key) implements Grader {

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    var written = Objects.requireNonNullElse(run.answer(), "");
    return key.of(evalCase).forbidden().stream()
        .map(pattern -> Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(written))
        .flatMap(matcher -> matcher.results().limit(1))
        .map(MatchResult::group)
        .findFirst()
        .map(words -> "forbidden words: \"%s\"".formatted(words.strip()));
  }
}
