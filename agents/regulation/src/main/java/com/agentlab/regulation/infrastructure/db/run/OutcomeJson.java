package com.agentlab.regulation.infrastructure.db.run;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.answer.AnswerRun;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@NoArgsConstructor(access = PRIVATE)
public final class OutcomeJson {

  private static final JsonMapper JSON =
      JsonMapper.builder().addMixIn(AnswerRun.class, NamedOutcome.class).build();

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
  @JsonSubTypes({
    @JsonSubTypes.Type(value = AnswerRun.Answered.class, name = "answered"),
    @JsonSubTypes.Type(value = AnswerRun.NotFound.class, name = "not-found"),
    @JsonSubTypes.Type(value = AnswerRun.Stopped.class, name = "stopped")
  })
  private interface NamedOutcome {}

  public static String write(AnswerRun outcome) {
    return JSON.writerFor(AnswerRun.class).writeValueAsString(outcome);
  }

  public static AnswerRun read(String json) {
    return JSON.readValue(json, AnswerRun.class);
  }
}
