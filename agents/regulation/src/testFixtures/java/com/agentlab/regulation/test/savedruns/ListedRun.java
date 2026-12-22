package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.domain.answer.AnswerRun;

import java.time.Instant;
import java.util.List;

import org.jspecify.annotations.Nullable;

record ListedRun(
    String id,
    Instant begunAt,
    @Nullable String question,
    List<String> acts,
    @Nullable AnswerRun outcome,
    boolean isGoing) {

  static final String NOT_KEPT = "(not kept)";

  String state() {
    if (outcome != null) {
      return outcome.outcome().name();
    }
    return isGoing ? "GOING" : "STOPPED";
  }

  String questionText() {
    return question == null ? NOT_KEPT : question;
  }

  String actKeys() {
    if (question == null) {
      return NOT_KEPT;
    }
    return acts.isEmpty() ? "all" : String.join(", ", acts);
  }
}
