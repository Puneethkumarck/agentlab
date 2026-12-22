package com.agentlab.regulation.domain.answer;

import java.util.regex.Pattern;

public record SavedRunId(String value) {

  public static final String FORM = "[A-Za-z0-9_-]{1,64}";

  private static final Pattern PATTERN = Pattern.compile(FORM);

  public SavedRunId {
    if (!PATTERN.matcher(value).matches()) {
      throw new IllegalArgumentException("Not the ID of a saved run");
    }
  }

  @Override
  public String toString() {
    return value;
  }
}
