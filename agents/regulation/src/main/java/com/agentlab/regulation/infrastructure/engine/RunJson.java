package com.agentlab.regulation.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.answer.AnswerRun;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@NoArgsConstructor(access = PRIVATE)
final class RunJson {

  private static final JsonMapper JSON =
      JsonMapper.builder().addMixIn(AnswerRun.class, NamedOutcome.class).build();

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
  @JsonSubTypes({
    @JsonSubTypes.Type(value = AnswerRun.Answered.class, name = "answered"),
    @JsonSubTypes.Type(value = AnswerRun.NotFound.class, name = "not-found"),
    @JsonSubTypes.Type(value = AnswerRun.Stopped.class, name = "stopped")
  })
  private interface NamedOutcome {}

  static String write(RunProgress progress) {
    return JSON.writeValueAsString(progress);
  }

  static String write(AnswerRun outcome) {
    return JSON.writerFor(AnswerRun.class).writeValueAsString(outcome);
  }

  static RunProgress progress(String json) {
    return JSON.readValue(json, RunProgress.class);
  }

  static AnswerRun outcome(String json) {
    return JSON.readValue(json, AnswerRun.class);
  }
}
