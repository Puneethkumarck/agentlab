package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.domain.answer.AnswerRun;

import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

record ListedRun(
    String id,
    Instant begunAt,
    @Nullable String question,
    List<String> acts,
    String state,
    @Nullable AnswerRun outcome,
    @Nullable Origin origin) {

  record Origin(String run, int step) {}

  static final String STOPPED = "STOPPED";
  static final String GOING = "GOING";
  static final String UNREADABLE = "UNREADABLE";
  private static final String NOT_KEPT = "(not kept)";
  private static final Pattern SPACE = Pattern.compile("\\s+");

  String questionText() {
    return question == null ? NOT_KEPT : SPACE.matcher(question).replaceAll(" ");
  }

  String actKeys() {
    if (question == null) {
      return NOT_KEPT;
    }
    return acts.isEmpty() ? "all" : String.join(", ", acts);
  }
}
