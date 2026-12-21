package com.agentlab.repodesk.domain.answer;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum AnswerKind {
  STATUS,
  PROBLEM,
  CODE,
  EXPLANATION;

  public static Optional<AnswerKind> named(@Nullable String word) {
    return Optional.ofNullable(word)
        .map(String::strip)
        .flatMap(name ->
            Arrays.stream(values()).filter(kind -> kind.word().equalsIgnoreCase(name)).findFirst());
  }

  public String word() {
    return name().toLowerCase(Locale.ROOT);
  }
}
