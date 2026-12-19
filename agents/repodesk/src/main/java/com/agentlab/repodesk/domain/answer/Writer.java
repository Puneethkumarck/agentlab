package com.agentlab.repodesk.domain.answer;

import org.jspecify.annotations.Nullable;

public record Writer(Kind kind, @Nullable String id) {

  public static final Writer AGENT = new Writer(Kind.AGENT, null);
  public static final Writer APP = new Writer(Kind.APP, null);

  public enum Kind {
    PERSON,
    AGENT,
    APP
  }

  public static Writer person(String id) {
    return new Writer(Kind.PERSON, id);
  }
}
