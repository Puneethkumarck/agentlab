package com.agentlab.repodesk.test.eval;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.regex.Pattern;

public record KeyPattern(String text) {

  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public KeyPattern {
    compiled(text);
  }

  boolean isIn(String answer) {
    return compiled(text).matcher(answer).find();
  }

  @Override
  public String toString() {
    return text;
  }

  private static Pattern compiled(String text) {
    return Pattern.compile(text, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);
  }
}
